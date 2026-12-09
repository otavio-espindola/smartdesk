package com.smartdesk.tickets;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, java.util.UUID> {

    Optional<SlaPolicy> findByPriorityAndActiveTrue(TicketPriority priority);
}
