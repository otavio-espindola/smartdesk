package com.smartdesk.tickets;

import com.smartdesk.users.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TicketDtos {

    private TicketDtos() {
    }

    public record NamedRef(UUID id, String name) {
    }

    public record UserRef(UUID id, String name, Role role) {
    }

    public record AttachmentDto(UUID id, String originalName, String contentType, long sizeBytes,
                                boolean internal, Instant createdAt) {
    }

    public record MessageDto(UUID id, UserRef author, String body, MessageVisibility visibility,
                             Instant createdAt) {
    }

    public record TicketSummaryDto(
            UUID id,
            String protocol,
            String title,
            TicketStatus status,
            TicketPriority priority,
            NamedRef category,
            UserRef requester,
            UserRef assignee,
            Instant slaDueAt,
            boolean overdue,
            int reopenCount,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record TicketDetailDto(
            TicketSummaryDto ticket,
            String description,
            List<MessageDto> messages,
            List<AttachmentDto> attachments,
            boolean canReopen
    ) {
    }

    public record CreateTicketRequest(
            @NotBlank(message = "Informe o título") @Size(max = 200) String title,
            @NotBlank(message = "Descreva o problema") @Size(max = 20000) String description,
            UUID categoryId,
            TicketPriority priority
    ) {
    }

    public record UpdateTicketRequest(
            @Size(max = 200) String title,
            @Size(max = 20000) String description,
            UUID categoryId,
            TicketPriority priority
    ) {
    }

    public record AssignTicketRequest(UUID assigneeId) {
    }

    public record ChangeStatusRequest(
            @NotNull(message = "Informe o novo estado") TicketStatus status,
            @Size(max = 500) String reason
    ) {
    }

    public record AddMessageRequest(
            @NotBlank(message = "Escreva uma mensagem") @Size(max = 10000) String body,
            MessageVisibility visibility
    ) {
    }

    public record CategoryDto(UUID id, String name, String description, boolean active) {
        public static CategoryDto from(Category category) {
            return new CategoryDto(category.getId(), category.getName(), category.getDescription(), category.isActive());
        }
    }

    public record CategoryRequest(
            @NotBlank(message = "Informe o nome") @Size(max = 80) String name,
            @Size(max = 255) String description,
            Boolean active
    ) {
    }

    public record SlaPolicyDto(TicketPriority priority, int resolutionHours, boolean active) {
        public static SlaPolicyDto from(SlaPolicy policy) {
            return new SlaPolicyDto(policy.getPriority(), policy.getResolutionHours(), policy.isActive());
        }
    }

    public record SlaUpdateRequest(@NotNull @Min(1) @Max(720) Integer resolutionHours) {
    }

    public record AttachmentDownload(String filename, String contentType, byte[] bytes) {
    }
}
