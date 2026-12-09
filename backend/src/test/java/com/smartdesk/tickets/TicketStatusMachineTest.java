package com.smartdesk.tickets;

import com.smartdesk.common.api.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketStatusMachineTest {

    private final TicketStatusMachine machine = new TicketStatusMachine();

    @Test
    void allowsTheHappyPath() {
        assertDoesNotThrow(() -> machine.validate(TicketStatus.ABERTO, TicketStatus.EM_ATENDIMENTO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.EM_ATENDIMENTO, TicketStatus.AGUARDANDO_CLIENTE));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.AGUARDANDO_CLIENTE, TicketStatus.EM_ATENDIMENTO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.EM_ATENDIMENTO, TicketStatus.RESOLVIDO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.RESOLVIDO, TicketStatus.FECHADO));
    }

    @Test
    void rejectsSkippingStates() {
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.ABERTO, TicketStatus.RESOLVIDO));
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.ABERTO, TicketStatus.FECHADO));
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.AGUARDANDO_CLIENTE, TicketStatus.FECHADO));
    }

    @Test
    void allowsCancellationFromNonTerminalStates() {
        assertDoesNotThrow(() -> machine.validate(TicketStatus.ABERTO, TicketStatus.CANCELADO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.EM_ATENDIMENTO, TicketStatus.CANCELADO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.RESOLVIDO, TicketStatus.CANCELADO));
    }

    @Test
    void cancelledIsTerminal() {
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.CANCELADO, TicketStatus.ABERTO));
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.CANCELADO, TicketStatus.EM_ATENDIMENTO));
    }

    @Test
    void resolvedAndClosedCanReopen() {
        assertDoesNotThrow(() -> machine.validate(TicketStatus.RESOLVIDO, TicketStatus.EM_ATENDIMENTO));
        assertDoesNotThrow(() -> machine.validate(TicketStatus.FECHADO, TicketStatus.EM_ATENDIMENTO));
    }

    @Test
    void rejectsSameState() {
        assertThrows(ApiException.class, () -> machine.validate(TicketStatus.ABERTO, TicketStatus.ABERTO));
    }
}
