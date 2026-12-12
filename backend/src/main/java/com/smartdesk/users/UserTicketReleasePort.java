package com.smartdesk.users;

import java.util.UUID;

/**
 * Porta para o domínio de chamados liberar os atendimentos de um usuário que
 * perdeu o acesso de equipe. Mantém o pacote {@code users} independente de
 * {@code tickets} (sem ciclo de dependências).
 */
public interface UserTicketReleasePort {

    /**
     * Remove o responsável dos chamados abertos do usuário e registra auditoria.
     *
     * @return quantidade de chamados devolvidos à fila
     */
    int releaseOpenTickets(UUID userId, String userName, AuthUser actor, String reason);
}
