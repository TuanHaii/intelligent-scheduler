package com.example.intelligent_scheduler.infrastructure.repository;

import com.example.intelligent_scheduler.domain.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {
        List<Conversation> findByUserIdOrderByCreatedAtDesc(UUID userId);

        Optional<Conversation> findByIdAndUserId(Long id, UUID userId);
}
