package com.smartdesk.tickets;

import com.smartdesk.audit.AuditService;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.common.api.PageResponse;
import com.smartdesk.common.storage.StorageService;
import com.smartdesk.tickets.TicketDtos.AddMessageRequest;
import com.smartdesk.tickets.TicketDtos.AssignTicketRequest;
import com.smartdesk.tickets.TicketDtos.AttachmentDownload;
import com.smartdesk.tickets.TicketDtos.AttachmentDto;
import com.smartdesk.tickets.TicketDtos.ChangeStatusRequest;
import com.smartdesk.tickets.TicketDtos.CreateTicketRequest;
import com.smartdesk.tickets.TicketDtos.MessageDto;
import com.smartdesk.tickets.TicketDtos.NamedRef;
import com.smartdesk.tickets.TicketDtos.TicketDetailDto;
import com.smartdesk.tickets.TicketDtos.TicketSummaryDto;
import com.smartdesk.tickets.TicketDtos.UpdateTicketRequest;
import com.smartdesk.tickets.TicketDtos.UserRef;
import com.smartdesk.users.AuthUser;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import com.smartdesk.users.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private static final Duration REOPEN_WINDOW = Duration.ofDays(7);
    private static final long MAX_ATTACHMENT_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_ATTACHMENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/gif",
            "image/webp",
            "text/plain",
            "text/csv",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/zip"
    );

    private final TicketRepository tickets;
    private final TicketMessageRepository messages;
    private final AttachmentRepository attachments;
    private final CategoryRepository categories;
    private final SlaService slaService;
    private final TicketStatusMachine statusMachine;
    private final ProtocolService protocolService;
    private final AuditService auditService;
    private final UserService userService;
    private final StorageService storageService;
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository tickets, TicketMessageRepository messages,
                         AttachmentRepository attachments, CategoryRepository categories,
                         SlaService slaService, TicketStatusMachine statusMachine,
                         ProtocolService protocolService, AuditService auditService,
                         UserService userService, StorageService storageService,
                         ApplicationEventPublisher events) {
        this.tickets = tickets;
        this.messages = messages;
        this.attachments = attachments;
        this.categories = categories;
        this.slaService = slaService;
        this.statusMachine = statusMachine;
        this.protocolService = protocolService;
        this.auditService = auditService;
        this.userService = userService;
        this.storageService = storageService;
        this.events = events;
    }

    // ---------- criação e consulta ----------

    @Transactional
    public TicketDetailDto create(AuthUser me, CreateTicketRequest request) {
        User requester = userService.get(me.id());
        Category category = resolveCategory(request.categoryId());
        TicketPriority priority = request.priority() == null ? TicketPriority.MEDIA : request.priority();

        Instant now = Instant.now();
        Ticket ticket = new Ticket();
        ticket.setProtocol(protocolService.next());
        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(TicketStatus.ABERTO);
        ticket.setRequester(requester);
        ticket.setSlaDueAt(slaService.resolveDueAt(priority, now));
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        tickets.save(ticket);

        auditService.log(me, ticket.getId(), "TICKET_CRIADO",
                Map.of("title", ticket.getTitle(), "status", TicketStatus.ABERTO.name()));
        events.publishEvent(new TicketCreatedEvent(ticket.getId()));
        return detail(me, ticket.getId());
    }

    public PageResponse<TicketSummaryDto> list(AuthUser me, TicketFilter filter, Pageable pageable) {
        Specification<Ticket> spec = buildSpecification(me, filter);
        return PageResponse.from(tickets.findAll(spec, pageable).map(this::summary));
    }

    public TicketDetailDto detail(AuthUser me, UUID id) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);

        List<TicketMessage> ticketMessages = messages.findByTicketIdOrderByCreatedAtAsc(id);
        if (!user.isStaff()) {
            ticketMessages = ticketMessages.stream()
                    .filter(message -> message.getVisibility() == MessageVisibility.PUBLICA)
                    .toList();
        }

        List<Attachment> ticketAttachments = attachments.findByTicketIdOrderByCreatedAtAsc(id);
        if (!user.isStaff()) {
            ticketAttachments = ticketAttachments.stream()
                    .filter(attachment -> !attachment.isInternal())
                    .toList();
        }

        return new TicketDetailDto(
                summary(ticket),
                ticket.getDescription(),
                ticketMessages.stream().map(this::messageDto).toList(),
                ticketAttachments.stream().map(this::attachmentDto).toList(),
                canReopen(user, ticket));
    }

    @Transactional(readOnly = true)
    public void assertAccess(AuthUser me, UUID ticketId) {
        requireAccess(userService.get(me.id()), find(ticketId));
    }

    @Transactional(readOnly = true)
    public Ticket getForStaff(AuthUser me, UUID id) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireStaffAccess(user, ticket);
        return ticket;
    }

    // ---------- alterações ----------

    @Transactional
    public TicketSummaryDto update(AuthUser me, UUID id, UpdateTicketRequest request) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);
        if (ticket.isTerminal()) {
            throw ApiException.conflict("Chamado encerrado");
        }

        if (request.title() != null || request.description() != null) {
            if (!user.isStaff() && !ticket.getRequester().getId().equals(user.getId())) {
                throw ApiException.forbidden("Apenas o solicitante pode editar o chamado");
            }
            if (!user.isStaff() && ticket.getStatus() != TicketStatus.ABERTO) {
                throw ApiException.conflict("Só é possível editar um chamado ainda aberto");
            }
            if (request.title() != null && !request.title().isBlank()) {
                ticket.setTitle(request.title().trim());
            }
            if (request.description() != null && !request.description().isBlank()) {
                ticket.setDescription(request.description().trim());
            }
        }

        if (request.categoryId() != null) {
            if (!user.isStaff()) {
                throw ApiException.forbidden("Somente a equipe altera a categoria");
            }
            Category category = resolveCategory(request.categoryId());
            ticket.setCategory(category);
            auditService.log(me, ticket.getId(), "TICKET_CATEGORIA_ALTERADA",
                    Map.of("category", category.getName()));
        }

        if (request.priority() != null && request.priority() != ticket.getPriority()) {
            if (!user.isStaff()) {
                throw ApiException.forbidden("Somente a equipe altera a prioridade");
            }
            ticket.setPriority(request.priority());
            ticket.setSlaDueAt(slaService.resolveDueAt(request.priority(), ticket.getCreatedAt()));
            auditService.log(me, ticket.getId(), "TICKET_PRIORIDADE_ALTERADA",
                    Map.of("priority", request.priority().name()));
        }

        return summary(ticket);
    }

    @Transactional
    public TicketSummaryDto assign(AuthUser me, UUID id, AssignTicketRequest request) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);
        if (!user.isStaff()) {
            throw ApiException.forbidden("Somente a equipe de atendimento assume chamados");
        }

        UUID targetId = request.assigneeId() == null ? user.getId() : request.assigneeId();
        if (!user.isAdmin() && !targetId.equals(user.getId())) {
            throw ApiException.forbidden("Atendentes só podem assumir chamados para si");
        }
        User target = userService.get(targetId);
        if (target.getRole() == Role.CLIENTE) {
            throw ApiException.badRequest("Um cliente não pode atender chamados");
        }
        if (!target.isActive()) {
            throw ApiException.badRequest("Um atendente inativo não pode receber chamados");
        }

        String previousAssignee = ticket.getAssignee() == null ? null : ticket.getAssignee().getName();
        ticket.setAssignee(target);
        if (ticket.getStatus() == TicketStatus.ABERTO) {
            applyStatus(ticket, TicketStatus.EM_ATENDIMENTO, user, "Chamado assumido por " + target.getName());
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("assignee", target.getName());
        if (previousAssignee != null) {
            details.put("previousAssignee", previousAssignee);
        }
        auditService.log(me, ticket.getId(), "TICKET_ATRIBUIDO", details);
        return summary(ticket);
    }

    @Transactional
    public TicketSummaryDto changeStatus(AuthUser me, UUID id, ChangeStatusRequest request) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);

        TicketStatus target = request.status();
        statusMachine.validate(ticket.getStatus(), target);

        if (target == TicketStatus.CANCELADO) {
            boolean isOwner = ticket.getRequester().getId().equals(user.getId());
            if (!user.isAdmin() && !isOwner) {
                throw ApiException.forbidden("Só o solicitante ou um administrador podem cancelar");
            }
        } else if (ticket.getStatus() == TicketStatus.FECHADO) {
            if (!user.isAdmin()) {
                throw ApiException.forbidden("Somente administradores reabrem chamados fechados");
            }
        } else if (!user.isStaff()) {
            throw ApiException.forbidden("Somente a equipe de atendimento pode fazer essa alteração");
        }

        applyStatus(ticket, target, user, request.reason());
        return summary(ticket);
    }

    @Transactional
    public TicketSummaryDto reopen(AuthUser me, UUID id) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);
        boolean isOwner = ticket.getRequester().getId().equals(user.getId());

        if (ticket.getStatus() == TicketStatus.RESOLVIDO) {
            if (!user.isAdmin() && !isOwner) {
                throw ApiException.forbidden("Somente o solicitante ou um administrador podem reabrir");
            }
            if (!user.isAdmin() && ticket.getResolvedAt() != null
                    && ticket.getResolvedAt().plus(REOPEN_WINDOW).isBefore(Instant.now())) {
                throw ApiException.conflict("O prazo de 7 dias para reabertura expirou");
            }
            applyStatus(ticket, TicketStatus.EM_ATENDIMENTO, user, "Reaberto pelo solicitante");
        } else if (ticket.getStatus() == TicketStatus.FECHADO) {
            if (!user.isAdmin()) {
                throw ApiException.forbidden("Somente administradores reabrem chamados fechados");
            }
            applyStatus(ticket, TicketStatus.EM_ATENDIMENTO, user, "Reaberto pelo administrador");
        } else {
            throw ApiException.conflict("Somente chamados resolvidos ou fechados podem ser reabertos");
        }
        return summary(ticket);
    }

    @Transactional
    public MessageDto addMessage(AuthUser me, UUID id, AddMessageRequest request) {
        User user = userService.get(me.id());
        Ticket ticket = find(id);
        requireAccess(user, ticket);
        if (ticket.isTerminal()) {
            throw ApiException.conflict("Chamado encerrado; reabra antes de responder");
        }

        MessageVisibility visibility = user.isStaff()
                ? (request.visibility() == null ? MessageVisibility.PUBLICA : request.visibility())
                : MessageVisibility.PUBLICA;

        TicketMessage message = new TicketMessage();
        message.setTicket(ticket);
        message.setAuthor(user);
        message.setBody(request.body().trim());
        message.setVisibility(visibility);
        message.setCreatedAt(Instant.now());
        messages.save(message);

        if (user.isStaff() && visibility == MessageVisibility.PUBLICA && ticket.getFirstResponseAt() == null) {
            ticket.setFirstResponseAt(message.getCreatedAt());
        }
        if (!user.isStaff() && ticket.getStatus() == TicketStatus.AGUARDANDO_CLIENTE) {
            applyStatus(ticket, TicketStatus.EM_ATENDIMENTO, user, "Cliente respondeu");
        }

        auditService.log(me, ticket.getId(),
                visibility == MessageVisibility.INTERNA ? "NOTA_INTERNA_ADICIONADA" : "MENSAGEM_ADICIONADA",
                Map.of("messageId", message.getId().toString()));
        return messageDto(message);
    }

    @Transactional
    public AttachmentDto uploadAttachment(AuthUser me, UUID ticketId, MultipartFile file, boolean internal) {
        User user = userService.get(me.id());
        Ticket ticket = find(ticketId);
        requireAccess(user, ticket);
        if (ticket.isTerminal()) {
            throw ApiException.conflict("Chamado encerrado");
        }
        validateAttachment(file);

        boolean effectiveInternal = user.isStaff() && internal;
        String storageKey = storageService.store(file);

        Attachment attachment = new Attachment();
        attachment.setTicket(ticket);
        attachment.setUploadedBy(user);
        attachment.setStorageKey(storageKey);
        attachment.setOriginalName(safeName(file));
        attachment.setContentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType());
        attachment.setSizeBytes(file.getSize());
        attachment.setInternal(effectiveInternal);
        attachments.save(attachment);

        auditService.log(me, ticket.getId(),
                effectiveInternal ? "ANEXO_INTERNO_ADICIONADO" : "ANEXO_ADICIONADO",
                Map.of("attachmentId", attachment.getId().toString(), "name", attachment.getOriginalName()));
        return attachmentDto(attachment);
    }

    public AttachmentDownload downloadAttachment(AuthUser me, UUID attachmentId) {
        User user = userService.get(me.id());
        Attachment attachment = attachments.findById(attachmentId)
                .orElseThrow(() -> ApiException.notFound("Anexo não encontrado"));
        requireAccess(user, attachment.getTicket());
        if (!user.isStaff() && attachment.isInternal()) {
            throw ApiException.notFound("Anexo não encontrado");
        }
        return new AttachmentDownload(attachment.getOriginalName(), attachment.getContentType(),
                storageService.load(attachment.getStorageKey()));
    }

    // ---------- regras internas ----------

    private void applyStatus(Ticket ticket, TicketStatus target, User actor, String reason) {
        TicketStatus from = ticket.getStatus();
        statusMachine.validate(from, target);

        Instant now = Instant.now();
        ticket.setStatus(target);
        switch (target) {
            case RESOLVIDO -> ticket.setResolvedAt(now);
            case FECHADO -> {
                if (ticket.getResolvedAt() == null) {
                    ticket.setResolvedAt(now);
                }
                ticket.setClosedAt(now);
            }
            case EM_ATENDIMENTO -> {
                if (from == TicketStatus.RESOLVIDO || from == TicketStatus.FECHADO) {
                    ticket.setReopenCount(ticket.getReopenCount() + 1);
                    ticket.setResolvedAt(null);
                    ticket.setClosedAt(null);
                }
            }
            default -> {
                // demais transições não alteram datas auxiliares
            }
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", from.name());
        details.put("to", target.name());
        if (reason != null && !reason.isBlank()) {
            details.put("reason", reason.trim());
        }
        auditService.log(actor.getId(), actor.getName(), ticket.getId(), "TICKET_STATUS_ALTERADO", details);
    }

    private void requireAccess(User user, Ticket ticket) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user.getRole() == Role.ATENDENTE) {
            if (ticket.getAssignee() != null && !ticket.getAssignee().getId().equals(user.getId())) {
                throw ApiException.forbidden("Chamado atribuído a outro atendente");
            }
            return;
        }
        if (!ticket.getRequester().getId().equals(user.getId())) {
            throw ApiException.notFound("Chamado não encontrado");
        }
    }

    private void requireStaffAccess(User user, Ticket ticket) {
        if (!user.isStaff()) {
            throw ApiException.forbidden("Ação restrita à equipe de atendimento");
        }
        if (user.getRole() == Role.ATENDENTE && ticket.getAssignee() != null
                && !ticket.getAssignee().getId().equals(user.getId())) {
            throw ApiException.forbidden("Chamado atribuído a outro atendente");
        }
    }

    private Ticket find(UUID id) {
        return tickets.findById(id).orElseThrow(() -> ApiException.notFound("Chamado não encontrado"));
    }

    private Category resolveCategory(UUID categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categories.findById(categoryId)
                .filter(Category::isActive)
                .orElseThrow(() -> ApiException.badRequest("Categoria inválida"));
    }

    private boolean canReopen(User user, Ticket ticket) {
        if (user.getRole() == Role.ADMIN) {
            return ticket.getStatus() == TicketStatus.RESOLVIDO || ticket.getStatus() == TicketStatus.FECHADO;
        }
        if (ticket.getRequester().getId().equals(user.getId()) && ticket.getStatus() == TicketStatus.RESOLVIDO) {
            return ticket.getResolvedAt() != null
                    && ticket.getResolvedAt().plus(REOPEN_WINDOW).isAfter(Instant.now());
        }
        return false;
    }

    private void validateAttachment(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Envie um arquivo");
        }
        if (file.getSize() > MAX_ATTACHMENT_SIZE) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Arquivo maior que o limite de 10 MB");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_ATTACHMENT_TYPES.contains(type)) {
            throw ApiException.badRequest("Tipo de arquivo não permitido: " + (type.isBlank() ? "desconhecido" : type));
        }
    }

    private String safeName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "arquivo";
        }
        return java.nio.file.Paths.get(name).getFileName().toString();
    }

    private Specification<Ticket> buildSpecification(AuthUser me, TicketFilter filter) {
        Specification<Ticket> spec = (root, query, cb) -> cb.conjunction();

        if (me.role() == Role.CLIENTE) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("requester").get("id"), me.id()));
        } else if (me.role() == Role.ATENDENTE) {
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.equal(root.get("assignee").get("id"), me.id()),
                    cb.isNull(root.get("assignee"))));
        }

        if (filter.status() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.priority() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priority"), filter.priority()));
        }
        if (filter.categoryId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), filter.categoryId()));
        }
        if (filter.assigneeId() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("assignee").get("id"), filter.assigneeId()));
        }
        if (Boolean.TRUE.equals(filter.overdue())) {
            spec = spec.and((root, query, cb) -> cb.and(
                    cb.lessThan(root.get("slaDueAt"), Instant.now()),
                    root.get("status").in(TicketStatus.ABERTO, TicketStatus.EM_ATENDIMENTO,
                            TicketStatus.AGUARDANDO_CLIENTE)));
        }
        if (filter.search() != null && !filter.search().isBlank()) {
            String like = "%" + filter.search().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.get("protocol")), like)));
        }
        return spec;
    }

    private TicketSummaryDto summary(Ticket ticket) {
        return new TicketSummaryDto(
                ticket.getId(),
                ticket.getProtocol(),
                ticket.getTitle(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory() == null ? null
                        : new NamedRef(ticket.getCategory().getId(), ticket.getCategory().getName()),
                userRef(ticket.getRequester()),
                ticket.getAssignee() == null ? null : userRef(ticket.getAssignee()),
                ticket.getSlaDueAt(),
                ticket.isOverdue(),
                ticket.getReopenCount(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    private MessageDto messageDto(TicketMessage message) {
        return new MessageDto(message.getId(), userRef(message.getAuthor()), message.getBody(),
                message.getVisibility(), message.getCreatedAt());
    }

    private AttachmentDto attachmentDto(Attachment attachment) {
        return new AttachmentDto(attachment.getId(), attachment.getOriginalName(), attachment.getContentType(),
                attachment.getSizeBytes(), attachment.isInternal(), attachment.getCreatedAt());
    }

    private UserRef userRef(User user) {
        return new UserRef(user.getId(), user.getName(), user.getRole());
    }
}
