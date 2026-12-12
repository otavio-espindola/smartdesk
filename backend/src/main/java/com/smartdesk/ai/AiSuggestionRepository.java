package com.smartdesk.ai;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AiSuggestionRepository extends JpaRepository<AiSuggestion, UUID> {

    List<AiSuggestion> findByTicketIdOrderByCreatedAtDesc(UUID ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AiSuggestion s where s.id = :id")
    Optional<AiSuggestion> findLockedById(@Param("id") UUID id);
}
