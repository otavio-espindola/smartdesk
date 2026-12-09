package com.smartdesk.seed;

import com.smartdesk.ai.AiSuggestion;
import com.smartdesk.ai.AiSuggestionKind;
import com.smartdesk.ai.AiSuggestionRepository;
import com.smartdesk.ai.AiSuggestionStatus;
import com.smartdesk.audit.AuditLog;
import com.smartdesk.audit.AuditLogRepository;
import com.smartdesk.tickets.AttachmentRepository;
import com.smartdesk.tickets.Category;
import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.tickets.MessageVisibility;
import com.smartdesk.tickets.ProtocolService;
import com.smartdesk.tickets.SlaService;
import com.smartdesk.tickets.Ticket;
import com.smartdesk.tickets.TicketMessage;
import com.smartdesk.tickets.TicketMessageRepository;
import com.smartdesk.tickets.TicketPriority;
import com.smartdesk.tickets.TicketRepository;
import com.smartdesk.tickets.TicketStatus;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import com.smartdesk.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Popula o ambiente de desenvolvimento com dados realistas de 6 meses.
 * Executa apenas quando app.seed.enabled=true e o banco ainda não tem usuários.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_PASSWORD = "SmartDesk@123";

    private final UserRepository users;
    private final CategoryRepository categories;
    private final TicketRepository tickets;
    private final TicketMessageRepository messages;
    private final AttachmentRepository attachments;
    private final AiSuggestionRepository aiSuggestions;
    private final AuditLogRepository auditLogs;
    private final PasswordEncoder passwordEncoder;
    private final ProtocolService protocolService;
    private final SlaService slaService;
    private final Random random = new Random(42);

    public DemoDataSeeder(UserRepository users, CategoryRepository categories, TicketRepository tickets,
                          TicketMessageRepository messages, AttachmentRepository attachments,
                          AiSuggestionRepository aiSuggestions, AuditLogRepository auditLogs,
                          PasswordEncoder passwordEncoder, ProtocolService protocolService, SlaService slaService) {
        this.users = users;
        this.categories = categories;
        this.tickets = tickets;
        this.messages = messages;
        this.attachments = attachments;
        this.aiSuggestions = aiSuggestions;
        this.auditLogs = auditLogs;
        this.passwordEncoder = passwordEncoder;
        this.protocolService = protocolService;
        this.slaService = slaService;
    }

    private record Template(String title, String description, String category) {
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template("Não consigo acessar minha conta",
                    "Ao tentar entrar no sistema recebo a mensagem de credenciais inválidas, mesmo após redefinir a senha. Preciso de acesso para concluir o trabalho do dia.",
                    "Conta e Acesso"),
            new Template("Erro ao gerar a fatura do mês",
                    "A tela de cobrança mostra um erro ao gerar a fatura. O valor aparece em branco e não consigo baixar o PDF.",
                    "Cobrança"),
            new Template("Sistema travando ao anexar arquivos",
                    "Quando envio um arquivo acima de 2 MB, a página congela e preciso recarregar. Acontece com PDF e planilhas.",
                    "Sistema"),
            new Template("Webhook não está recebendo eventos",
                    "Configurei o webhook da integração, mas nenhum evento chega desde ontem. Já validei a URL no painel.",
                    "Integração"),
            new Template("Conexão instável no escritório",
                    "A internet cai por alguns minutos várias vezes ao dia. O restante do prédio parece normal.",
                    "Rede e Conectividade"),
            new Template("Impressora do setor não imprime",
                    "A impressora aparece online, mas os documentos ficam na fila e não saem.",
                    "Hardware"),
            new Template("Dúvida sobre o manual de integração",
                    "Gostaria de saber se o guia de integração cobre autenticação via token de serviço.",
                    "Documentação"),
            new Template("Solicitação de novo recurso",
                    "Seria útil ter um filtro por período no relatório de atendimentos. Hoje preciso exportar e filtrar manualmente.",
                    "Suporte Geral"),
            new Template("Login redireciona para tela em branco",
                    "Depois de informar usuário e senha, sou redirecionado para uma página em branco. Já tentei em dois navegadores.",
                    "Conta e Acesso"),
            new Template("Cobrança duplicada no cartão",
                    "Identifiquei duas cobranças iguais no cartão no mesmo dia. Preciso de uma verificação e, se possível, do estorno.",
                    "Cobrança"),
            new Template("Integração retornando erro 500",
                    "A chamada da API de pedidos retorna erro 500 intermitente. O payload está correto segundo a documentação.",
                    "Integração"),
            new Template("VPN desconectando a cada hora",
                    "A VPN cai aproximadamente a cada hora e preciso reconectar manualmente. Isso atrapalha acessos remotos.",
                    "Rede e Conectividade"),
            new Template("Monitor piscando sem parar",
                    "O monitor secundário pisca quando conectado ao dock. Já troquei o cabo e o problema continua.",
                    "Hardware"),
            new Template("Onde encontro o changelog da API?",
                    "Preciso acompanhar mudanças da API. O changelog fica dentro do portal de documentação ou em outro endereço?",
                    "Documentação"),
            new Template("Relatório mensal não exporta",
                    "Ao clicar em exportar o relatório mensal em CSV, nada acontece. Em PDF funciona normalmente.",
                    "Sistema"),
            new Template("Pedido de orientação sobre permissões",
                    "Quero entender a diferença entre as permissões de administrador e de atendente antes de convidar a equipe.",
                    "Suporte Geral")
    );

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            log.info("Seed ignorado: o banco já possui usuários.");
            return;
        }

        User admin = createUser("Ana Administradora", "admin@smartdesk.dev", Role.ADMIN);
        List<User> agents = List.of(
                createUser("Bruno Carvalho", "bruno@smartdesk.dev", Role.ATENDENTE),
                createUser("Carla Mendes", "carla@smartdesk.dev", Role.ATENDENTE),
                createUser("Diego Rocha", "diego@smartdesk.dev", Role.ATENDENTE),
                createUser("Elisa Prado", "elisa@smartdesk.dev", Role.ATENDENTE),
                createUser("Felipe Nunes", "felipe@smartdesk.dev", Role.ATENDENTE));

        List<User> customers = List.of(
                createUser("João Silva", "joao@cliente.dev", Role.CLIENTE),
                createUser("Maria Oliveira", "maria@cliente.dev", Role.CLIENTE),
                createUser("Pedro Santos", "pedro@cliente.dev", Role.CLIENTE),
                createUser("Luiza Costa", "luiza@cliente.dev", Role.CLIENTE),
                createUser("Rafael Almeida", "rafael@cliente.dev", Role.CLIENTE),
                createUser("Beatriz Lima", "beatriz@cliente.dev", Role.CLIENTE),
                createUser("Gustavo Souza", "gustavo@cliente.dev", Role.CLIENTE),
                createUser("Helena Ferreira", "helena@cliente.dev", Role.CLIENTE),
                createUser("Igor Martins", "igor@cliente.dev", Role.CLIENTE),
                createUser("Juliana Ramos", "juliana@cliente.dev", Role.CLIENTE),
                createUser("Kevin Barbosa", "kevin@cliente.dev", Role.CLIENTE),
                createUser("Larissa Duarte", "larissa@cliente.dev", Role.CLIENTE));

        List<Category> categoryList = categories.findAll();
        Instant now = Instant.now();

        int total = 180;
        for (int i = 0; i < total; i++) {
            Template template = TEMPLATES.get(i % TEMPLATES.size());
            Category category = categoryList.stream()
                    .filter(c -> c.getName().equals(template.category()))
                    .findFirst()
                    .orElse(categoryList.get(i % categoryList.size()));
            User requester = customers.get(random.nextInt(customers.size()));
            User agent = agents.get(random.nextInt(agents.size()));
            TicketPriority priority = randomPriority();
            TicketStatus status = randomStatus();

            Instant createdAt = now.minus(1 + random.nextInt(169), ChronoUnit.DAYS)
                    .minus(random.nextInt(20), ChronoUnit.HOURS)
                    .minus(random.nextInt(60), ChronoUnit.MINUTES);

            Ticket ticket = new Ticket();
            ticket.setProtocol(protocolService.next());
            ticket.setTitle(template.title());
            ticket.setDescription(template.description());
            ticket.setCategory(category);
            ticket.setPriority(priority);
            ticket.setStatus(status);
            ticket.setRequester(requester);
            ticket.setAssignee(status == TicketStatus.ABERTO && random.nextBoolean() ? null : agent);
            ticket.setSlaDueAt(slaService.resolveDueAt(priority, createdAt));
            ticket.setReopenCount(status != TicketStatus.ABERTO && random.nextInt(8) == 0 ? 1 : 0);
            ticket.setCreatedAt(createdAt);
            ticket.setUpdatedAt(createdAt);

            Instant resolvedAt = null;
            Instant closedAt = null;
            if (status == TicketStatus.RESOLVIDO || status == TicketStatus.FECHADO) {
                resolvedAt = cap(createdAt.plus(Duration.ofHours(2 + random.nextInt(120))), now);
                if (status == TicketStatus.FECHADO) {
                    closedAt = cap(resolvedAt.plus(Duration.ofHours(2 + random.nextInt(72))), now);
                    if (closedAt.isBefore(resolvedAt)) {
                        closedAt = resolvedAt;
                    }
                }
            }
            ticket.setResolvedAt(resolvedAt);
            ticket.setClosedAt(closedAt);
            tickets.save(ticket);

            audit(ticket, requester, "TICKET_CRIADO",
                    "{\"title\":\"" + jsonSafe(ticket.getTitle()) + "\",\"status\":\"ABERTO\"}", createdAt);
            if (status != TicketStatus.ABERTO) {
                audit(ticket, agent, "TICKET_STATUS_ALTERADO",
                        "{\"from\":\"ABERTO\",\"to\":\"" + status.name() + "\"}", createdAt.plus(Duration.ofMinutes(30)));
            }

            Instant lastActivity = seedMessages(ticket, requester, agent, now);
            seedAiSuggestion(ticket, category, status, now);
            if (lastActivity.isAfter(ticket.getUpdatedAt())) {
                ticket.setUpdatedAt(lastActivity);
            }
            if (closedAt != null) {
                ticket.setUpdatedAt(closedAt);
            }
        }

        log.info("Seed concluído: {} usuários e {} chamados de demonstração.", users.count(), tickets.count());
        log.info("Login demo: admin@smartdesk.dev / {}", DEMO_PASSWORD);
    }

    private Instant seedMessages(Ticket ticket, User requester, User agent, Instant now) {
        int count = 1 + random.nextInt(4);
        Instant at = ticket.getCreatedAt().plus(Duration.ofMinutes(10));
        Instant last = at;
        List<String> staffReplies = List.of(
                "Olá! Recebi o seu chamado e já estou analisando o caso. Pode me confirmar o horário em que o problema começou?",
                "Consegui reproduzir o problema por aqui. Vou aplicar uma correção e te aviso em seguida.",
                "Fiz um ajuste na configuração. Pode testar novamente e me dizer se continua acontecendo?",
                "Preciso de mais um detalhe: o erro aparece em todos os navegadores ou apenas em um?");
        List<String> customerReplies = List.of(
                "O problema continua acontecendo, infelizmente.",
                "Testei agora e funcionou. Obrigado pelo retorno!",
                "Anexei um print do erro na conversa.",
                "Acontece principalmente no período da manhã.");

        for (int i = 0; i < count; i++) {
            User author = i == 0 || i % 2 == 0 ? requester : agent;
            String body = i == 0 ? ticket.getDescription()
                    : author.getRole() == Role.CLIENTE
                    ? pick(customerReplies)
                    : pick(staffReplies);
            MessageVisibility visibility = author.getRole() != Role.CLIENTE && random.nextInt(5) == 0
                    ? MessageVisibility.INTERNA : MessageVisibility.PUBLICA;

            at = at.plus(Duration.ofMinutes(30 + random.nextInt(700)));
            if (at.isAfter(now)) {
                at = now.minus(Duration.ofMinutes(5));
            }
            TicketMessage message = new TicketMessage();
            message.setTicket(ticket);
            message.setAuthor(author);
            message.setBody(body);
            message.setVisibility(visibility);
            message.setCreatedAt(at);
            messages.save(message);
            last = at;

            if (author.getRole() != Role.CLIENTE && visibility == MessageVisibility.PUBLICA
                    && ticket.getFirstResponseAt() == null) {
                ticket.setFirstResponseAt(at);
            }
            if (author.getRole() != Role.CLIENTE && visibility == MessageVisibility.INTERNA) {
                audit(ticket, author, "NOTA_INTERNA_ADICIONADA", "{\"messageId\":\"" + message.getId() + "\"}", at);
            }
        }
        return last;
    }

    private void seedAiSuggestion(Ticket ticket, Category category, TicketStatus status, Instant now) {
        if (random.nextInt(3) != 0) {
            return;
        }
        AiSuggestion suggestion = new AiSuggestion();
        suggestion.setTicket(ticket);
        suggestion.setKind(random.nextBoolean() ? AiSuggestionKind.CLASSIFICACAO : AiSuggestionKind.PRIORIDADE);
        AiSuggestionStatus suggestionStatus = random.nextInt(5) == 0 ? AiSuggestionStatus.PENDENTE
                : random.nextBoolean() ? AiSuggestionStatus.ACEITA : AiSuggestionStatus.REJEITADA;
        suggestion.setStatus(suggestionStatus);
        suggestion.setProvider("mock");
        suggestion.setModel("mock");
        suggestion.setCreatedAt(cap(ticket.getCreatedAt().plus(Duration.ofMinutes(20)), now));
        if (suggestion.getKind() == AiSuggestionKind.CLASSIFICACAO) {
            suggestion.setPayload("{\"categoryId\":\"" + category.getId() + "\",\"categoryName\":\""
                    + jsonSafe(category.getName()) + "\",\"confidence\":0.78,\"rationale\":\"Classificação simulada para a demo.\"}");
        } else {
            suggestion.setPayload("{\"priority\":\"" + ticket.getPriority().name()
                    + "\",\"confidence\":0.74,\"rationale\":\"Urgência estimada para a demo.\",\"signals\":[\"texto do chamado\"]}");
        }
        if (suggestionStatus != AiSuggestionStatus.PENDENTE) {
            suggestion.setDecidedAt(suggestion.getCreatedAt().plus(Duration.ofMinutes(5)));
        }
        if (status != TicketStatus.ABERTO) {
            suggestion.setDecidedBy(ticket.getAssignee() == null ? null : ticket.getAssignee().getId());
        }
        aiSuggestions.save(suggestion);
    }

    private void audit(Ticket ticket, User actor, String action, String details, Instant at) {
        AuditLog entry = new AuditLog();
        entry.setActorId(actor.getId());
        entry.setActorName(actor.getName());
        entry.setTicketId(ticket.getId());
        entry.setAction(action);
        entry.setDetails(details);
        entry.setCreatedAt(cap(at, Instant.now()));
        auditLogs.save(entry);
    }

    private User createUser(String name, String email, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setRole(role);
        user.setActive(true);
        return users.save(user);
    }

    private TicketPriority randomPriority() {
        int roll = random.nextInt(100);
        if (roll < 10) {
            return TicketPriority.CRITICA;
        }
        if (roll < 35) {
            return TicketPriority.ALTA;
        }
        if (roll < 75) {
            return TicketPriority.MEDIA;
        }
        return TicketPriority.BAIXA;
    }

    private TicketStatus randomStatus() {
        int roll = random.nextInt(100);
        if (roll < 50) {
            return TicketStatus.FECHADO;
        }
        if (roll < 65) {
            return TicketStatus.RESOLVIDO;
        }
        if (roll < 75) {
            return TicketStatus.AGUARDANDO_CLIENTE;
        }
        if (roll < 85) {
            return TicketStatus.EM_ATENDIMENTO;
        }
        if (roll < 97) {
            return TicketStatus.ABERTO;
        }
        return TicketStatus.CANCELADO;
    }

    private <T> T pick(List<T> values) {
        return values.get(random.nextInt(values.size()));
    }

    private Instant cap(Instant value, Instant max) {
        return value.isAfter(max) ? max.minusSeconds(60) : value;
    }

    private String jsonSafe(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "'").replace("\n", " ");
    }
}
