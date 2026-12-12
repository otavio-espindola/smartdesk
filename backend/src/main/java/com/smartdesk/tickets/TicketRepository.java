package com.smartdesk.tickets;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {

    Optional<Ticket> findByProtocol(String protocol);

    List<Ticket> findByAssigneeIdAndStatusIn(UUID assigneeId, Collection<TicketStatus> statuses);

    @Query("select t from Ticket t where t.status = :status and t.resolvedAt is not null and t.resolvedAt < :before")
    List<Ticket> findResolvedBefore(@Param("status") TicketStatus status, @Param("before") Instant before);
}
