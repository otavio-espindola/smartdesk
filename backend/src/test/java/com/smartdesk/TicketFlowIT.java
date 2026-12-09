package com.smartdesk;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartdesk.tickets.Category;
import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers(disabledWithoutDocker = true)
class TicketFlowIT extends IntegrationTestBase {

    @Autowired
    private CategoryRepository categories;

    private User admin;
    private User agent;
    private User customer;
    private User otherCustomer;
    private Category accessCategory;
    private Category generalCategory;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        admin = createUser("Admin Teste", "admin." + suffix + "@teste.dev", Role.ADMIN);
        agent = createUser("Agente Teste", "agente." + suffix + "@teste.dev", Role.ATENDENTE);
        customer = createUser("Cliente Teste", "cliente." + suffix + "@teste.dev", Role.CLIENTE);
        otherCustomer = createUser("Outro Cliente", "outro." + suffix + "@teste.dev", Role.CLIENTE);
        accessCategory = categories.findByNameIgnoreCase("Conta e Acesso").orElseThrow();
        generalCategory = categories.findByNameIgnoreCase("Suporte Geral").orElseThrow();
    }

    private String createTicket(String token, Category category, String title, String description) throws Exception {
        String body = """
                {"title":"%s","description":"%s","categoryId":"%s","priority":"ALTA"}
                """.formatted(title, description, category.getId());
        String response = mvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticket.status").value("ABERTO"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).path("ticket").path("id").asText();
    }

    private String createTicket(String token) throws Exception {
        return createTicket(token, accessCategory, "Não consigo entrar", "Minha senha é recusada no login");
    }

    @Test
    void customerSeesOnlyOwnTickets() throws Exception {
        String customerToken = login(customer.getEmail());
        String otherToken = login(otherCustomer.getEmail());
        String id = createTicket(customerToken);

        mvc.perform(get("/api/v1/tickets/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(otherToken)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/tickets/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket.protocol").isNotEmpty());
    }

    @Test
    void agentAssumesResolvesAndCustomerReopens() throws Exception {
        String customerToken = login(customer.getEmail());
        String agentToken = login(agent.getEmail());
        String id = createTicket(customerToken);

        mvc.perform(post("/api/v1/tickets/{id}/assign", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"))
                .andExpect(jsonPath("$.assignee.id").value(agent.getId().toString()));

        mvc.perform(post("/api/v1/tickets/{id}/messages", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Nota interna: verificar logs\",\"visibility\":\"INTERNA\"}"))
                .andExpect(status().isCreated());

        String detail = mvc.perform(get("/api/v1/tickets/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode messages = mapper.readTree(detail).path("messages");
        assertEquals(0, messages.size(), "cliente não pode ver notas internas");

        mvc.perform(post("/api/v1/tickets/{id}/status", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVIDO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVIDO"));

        mvc.perform(post("/api/v1/tickets/{id}/reopen", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"))
                .andExpect(jsonPath("$.reopenCount").value(1));
    }

    @Test
    void customerCannotAssignOrChangePriority() throws Exception {
        String customerToken = login(customer.getEmail());
        String id = createTicket(customerToken);

        mvc.perform(post("/api/v1/tickets/{id}/assign", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/tickets/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\":\"CRITICA\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aiSuggestionOnlyChangesTheTicketAfterAcceptance() throws Exception {
        String customerToken = login(customer.getEmail());
        String agentToken = login(agent.getEmail());
        String id = createTicket(customerToken, generalCategory, "Login bloqueado",
                "Não consigo acessar minha conta, a senha é recusada");

        mvc.perform(post("/api/v1/tickets/{id}/assign", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk());

        String suggestion = mvc.perform(post("/api/v1/tickets/{id}/ai/classify", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.categoryName").value("Conta e Acesso"))
                .andReturn().getResponse().getContentAsString();
        String suggestionId = mapper.readTree(suggestion).path("id").asText();

        mvc.perform(get("/api/v1/tickets/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(jsonPath("$.ticket.category.name").value("Suporte Geral"));

        mvc.perform(post("/api/v1/ai/suggestions/{id}/accept", suggestionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITA"));

        mvc.perform(get("/api/v1/tickets/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(agentToken)))
                .andExpect(jsonPath("$.ticket.category.name").value("Conta e Acesso"));
    }

    @Test
    void adminSeesAnalyticsAndCustomerDoesNot() throws Exception {
        String customerToken = login(customer.getEmail());
        String adminToken = login(admin.getEmail());
        createTicket(customerToken);
        createTicket(customerToken);

        mvc.perform(get("/api/v1/analytics/overview").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2));

        mvc.perform(get("/api/v1/analytics/overview").header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isForbidden());
    }
}
