package com.smartdesk.tickets;

import com.smartdesk.common.api.ApiException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class TicketStatusMachine {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED.put(TicketStatus.ABERTO, EnumSet.of(TicketStatus.EM_ATENDIMENTO, TicketStatus.CANCELADO));
        ALLOWED.put(TicketStatus.EM_ATENDIMENTO,
                EnumSet.of(TicketStatus.AGUARDANDO_CLIENTE, TicketStatus.RESOLVIDO, TicketStatus.CANCELADO));
        ALLOWED.put(TicketStatus.AGUARDANDO_CLIENTE,
                EnumSet.of(TicketStatus.EM_ATENDIMENTO, TicketStatus.RESOLVIDO, TicketStatus.CANCELADO));
        ALLOWED.put(TicketStatus.RESOLVIDO,
                EnumSet.of(TicketStatus.FECHADO, TicketStatus.EM_ATENDIMENTO, TicketStatus.CANCELADO));
        ALLOWED.put(TicketStatus.FECHADO, EnumSet.of(TicketStatus.EM_ATENDIMENTO));
        ALLOWED.put(TicketStatus.CANCELADO, EnumSet.noneOf(TicketStatus.class));
    }

    public void validate(TicketStatus from, TicketStatus to) {
        if (from == to) {
            throw ApiException.conflict("O chamado já está neste estado");
        }
        if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
            throw ApiException.conflict("Transição inválida: " + from + " → " + to);
        }
    }

    public boolean isTerminal(TicketStatus status) {
        return status == TicketStatus.FECHADO || status == TicketStatus.CANCELADO;
    }
}
