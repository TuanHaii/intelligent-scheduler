package com.example.intelligent_scheduler.infrastructure.ai.memory;

import com.example.intelligent_scheduler.domain.entity.Conversation;
import com.example.intelligent_scheduler.domain.entity.Message;
import com.example.intelligent_scheduler.domain.enums.MessageRole;
import com.example.intelligent_scheduler.infrastructure.repository.ConversationRepository;
import com.example.intelligent_scheduler.infrastructure.repository.MessageRepository;
import dev.langchain4j.data.message.*;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.example.intelligent_scheduler.domain.enums.MessageRole.USER;


@Component
public class PersistentChatMemoryStore implements ChatMemoryStore {
    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;

    public PersistentChatMemoryStore(final MessageRepository messageRepository, final ConversationRepository conversationRepository) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        Long conversationId = (Long) memoryId;

        List<Message> dbMessages = messageRepository.findByConversationIdOrderByIdAsc(conversationId);
        // dich tu json -> object cho LangChain4j
        return dbMessages.stream()
                .map(this::toChatMessage)
                .toList();
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        Long conversationId = (Long) memoryId;
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow(() -> new RuntimeException("conversation not found"));

        // xoa tin nhắn cũ của session này và lưu nguyên list tin nhắn mới vào database, đảm bảo đồng bộ giữa DB và bộ nhớ của LangChain4j
        messageRepository.deleteByConversationId(conversationId);

//        List<Message> newDbMessages = messages.stream()
//                //filter tự động bỏ tool messages. tool message chỉ tồn tại trong langchain4j không cần lưu db
//                .filter(message ->
//                        message instanceof UserMessage
//                                || message instanceof AiMessage
//                )
//
//                .map(chatMessage -> {
//
//                    MessageRole role;
//
//                    if (chatMessage instanceof UserMessage) {
//                        role = MessageRole.USER;
//                    } else {
//                        role = MessageRole.AI;
//                    }
//
//                    return Message.builder()
//                            .conversation(conversation)
//                            .role(role)
//                            .content(extractMessageContent(chatMessage))
//                            .build();
//                })
//                .filter(Objects::nonNull)
//                .toList();
        List<Message> newDbMessages = messages.stream()
                // chỉ giữ các loại message ta quan tâm (User / AI / System)
                .filter(chatMessage ->
                        chatMessage instanceof UserMessage
                                || chatMessage instanceof AiMessage
                                || chatMessage instanceof SystemMessage
                )
                // chuyển đổi bằng toEntity (nó có thể trả về null để biểu thị message bỏ qua)
                .map(chatMessage -> toEntity(chatMessage, conversation))
                // loại bỏ các kết quả null (ví dụ AI trả về null khi text blank)
                .filter(Objects::nonNull)
                .toList();

        messageRepository.saveAll(newDbMessages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        Long conversationId = (Long) memoryId;
        messageRepository.deleteByConversationId(conversationId);
    }


    // method helper để chuyển đổi giữa ChatMessage và Message entity,
    // đảm bảo dữ liệu được lưu trữ đúng định dạng trong database và có thể sử dụng được trong LangChain4j
    private ChatMessage toChatMessage(Message message) {
        return switch (message.getRole()) {

            case USER -> UserMessage.from(message.getContent());

            case AI -> AiMessage.from(message.getContent());

            case SYSTEM -> SystemMessage.from(message.getContent());
        };
    }

    // method helper để chuyển đổi từ ChatMessage sang Message entity, giúp lưu trữ dữ liệu vào database một cách nhất quán và dễ dàng truy xuất sau này
    private Message toEntity(ChatMessage chatMessage, Conversation conversation) {
        if (chatMessage instanceof SystemMessage systemMessage) {

            return Message.builder()
                    .conversation(conversation)
                    .role(MessageRole.SYSTEM)
                    .content(systemMessage.text())
                    .build();
        }

        if (chatMessage instanceof UserMessage userMessage) {
            return Message.builder()
                    .conversation(conversation)
                    .role(USER)
                    .content(userMessage.singleText())
                    .build();
        }
        if (chatMessage instanceof AiMessage aiMessage) {
            String text = aiMessage.text();
            String safe = text == null ? "" : text;
            return Message.builder()
                    .conversation(conversation)
                    .role(MessageRole.AI)
                    .content(safe)
                    .build();
        }
        throw new IllegalArgumentException(
                "Unsupported message type: "
                        + chatMessage.getClass().getName()
        );
    }


    // method helper
    private String extractMessageContent(ChatMessage message) {

        if (message instanceof UserMessage userMessage) {
            return userMessage.singleText();
        }

        if (message instanceof AiMessage aiMessage) {
            return aiMessage.text();
        }

        return "";
    }
}
