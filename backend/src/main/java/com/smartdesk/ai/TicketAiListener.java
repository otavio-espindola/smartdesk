package com.smartdesk.ai;

import com.smartdesk.tickets.TicketCreatedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TicketAiListener {

    private final AiService aiService;

    public TicketAiListener(AiService aiService) {
        this.aiService = aiService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketCreated(TicketCreatedEvent event) {
        aiService.autoSuggest(event.ticketId());
    }
}
