package com.smartdesk.tickets;

import com.smartdesk.common.api.PageResponse;
import com.smartdesk.common.api.PageableSortSupport;
import com.smartdesk.tickets.TicketDtos.AddMessageRequest;
import com.smartdesk.tickets.TicketDtos.AssignTicketRequest;
import com.smartdesk.tickets.TicketDtos.AttachmentDto;
import com.smartdesk.tickets.TicketDtos.ChangeStatusRequest;
import com.smartdesk.tickets.TicketDtos.CreateTicketRequest;
import com.smartdesk.tickets.TicketDtos.MessageDto;
import com.smartdesk.tickets.TicketDtos.TicketDetailDto;
import com.smartdesk.tickets.TicketDtos.TicketSummaryDto;
import com.smartdesk.tickets.TicketDtos.UpdateTicketRequest;
import com.smartdesk.audit.AuditDtos.TicketEventDto;
import com.smartdesk.audit.AuditService;
import com.smartdesk.users.AuthUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final AuditService auditService;

    public TicketController(TicketService ticketService, AuditService auditService) {
        this.ticketService = ticketService;
        this.auditService = auditService;
    }

    @GetMapping
    public PageResponse<TicketSummaryDto> list(
            @AuthenticationPrincipal AuthUser me,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID assigneeId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean overdue,
            @PageableDefault(size = 20) Pageable pageable) {
        Pageable sorted = PageableSortSupport.sanitize(pageable, "createdAt",
                "createdAt", "updatedAt", "priority", "status", "protocol", "slaDueAt");
        return ticketService.list(me,
                new TicketFilter(status, priority, categoryId, assigneeId, search, overdue), sorted);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDetailDto create(@AuthenticationPrincipal AuthUser me,
                                  @Valid @RequestBody CreateTicketRequest request) {
        return ticketService.create(me, request);
    }

    @GetMapping("/{id}")
    public TicketDetailDto detail(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return ticketService.detail(me, id);
    }

    @PatchMapping("/{id}")
    public TicketSummaryDto update(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                   @Valid @RequestBody UpdateTicketRequest request) {
        return ticketService.update(me, id, request);
    }

    @PostMapping("/{id}/assign")
    public TicketSummaryDto assign(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                   @RequestBody(required = false) AssignTicketRequest request) {
        return ticketService.assign(me, id, request == null ? new AssignTicketRequest(null) : request);
    }

    @PostMapping("/{id}/status")
    public TicketSummaryDto changeStatus(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                         @Valid @RequestBody ChangeStatusRequest request) {
        return ticketService.changeStatus(me, id, request);
    }

    @PostMapping("/{id}/reopen")
    public TicketSummaryDto reopen(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return ticketService.reopen(me, id);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto addMessage(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                 @Valid @RequestBody AddMessageRequest request) {
        return ticketService.addMessage(me, id, request);
    }

    @PostMapping(value = "/{id}/attachments", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttachmentDto uploadAttachment(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                          @RequestPart("file") MultipartFile file,
                                          @RequestParam(defaultValue = "false") boolean internal) {
        return ticketService.uploadAttachment(me, id, file, internal);
    }

    @GetMapping("/{id}/events")
    public List<TicketEventDto> events(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        ticketService.assertAccess(me, id);
        return auditService.ticketEvents(id, me.isStaff());
    }
}
