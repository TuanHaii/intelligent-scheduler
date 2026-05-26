package com.example.intelligent_scheduler.domain.entity;

import com.example.intelligent_scheduler.domain.enums.MessageRole;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Data
@Table(name = "messages")
@NoArgsConstructor @AllArgsConstructor @Builder
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "message_seq_gen")
    @SequenceGenerator(name = "message_seq_gen", sequenceName = "messages_id_seq", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    @JsonIgnore
    private Conversation conversation;

    // role: phân biệt ai gửi tin nhắn, nếu là user thì sẽ là "USER", nếu là AI thì sẽ là "AI", nếu là hệ thống thì sẽ là "SYSTEM", nếu là công cụ thì sẽ là "TOOL"
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private MessageRole role; // "USER", "AI", "SYSTEM", "TOOL"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
    }
}
