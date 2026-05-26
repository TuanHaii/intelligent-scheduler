package com.example.intelligent_scheduler.infrastructure.repository;

import com.example.intelligent_scheduler.domain.entity.Message;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationIdOrderByIdAsc(Long conversationId);
    @Modifying
    @Transactional
    void deleteByConversationId(Long conversationId);
}
