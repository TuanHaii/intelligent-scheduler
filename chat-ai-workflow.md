# Chat & AI Workflow

## Kiến trúc tổng quan

Công nghệ: **Spring Boot 3.4.5 + langchain4j 0.36.2 + Gemini API (GoogleAiGeminiChatModel, không qua OpenAI).**

```
Người dùng → HTTP Request → Controller → Service → AI Assistant (langchain4j + Gemini)
                                                    ↕
                                              Tool (ScheduleTools)
                                                    ↕
                                              ScheduleService (DB)
```

Luồng request đi qua 4 layer: **Presentation** → **Application** → **Infrastructure (AI)** → **Domain/DB**.

---

## Danh sách file theo layer

### 1. Presentation Layer (Controllers)

| File | Vai trò |
|------|---------|
| `presentation/controller/ChatController.java` | API `POST /api/v1/chat/{conversationId}` – nhận message từ user, gọi `ChatService.chat()`, trả về `ChatResponse`. |
| `presentation/controller/ConversationController.java` | CRUD conversation: `POST /api/v1/conversations` (tạo mới), `GET /api/v1/conversations` (danh sách), `GET /api/v1/conversations/{id}` (chi tiết). |
| `presentation/common/dto/ApiResponse.java` | Wrapper response chung: `{ status, message, data }`. Dùng cho mọi API response. |

### 2. Application Layer – Chat Service

| File | Vai trò |
|------|---------|
| `application/chat/service/ChatService.java` | Interface: `chat(UUID userId, Long conversationId, String userMessage) → String`. |
| `application/chat/service/impl/ChatApplicationService.java` | Implementation: lưu message USER vào DB, lấy timezone user, gọi `SchedulerAssistant.chat()` (AI), lưu message ASSISTANT. Nếu AI lỗi → trả fallback tiếng Việt. |
| `application/chat/service/ConversationService.java` | Interface: CRUD conversation. |
| `application/chat/service/impl/ConversationServiceImpl.java` | Implementation: tạo conversation, lấy danh sách, lấy chi tiết kèm messages. |
| `application/chat/utils/DateResolver.java` | Parse ngày tháng: regex `dd/MM` / `dd/MM/yyyy` → `LocalDate`, preprocessing từ khóa TV → TA, fallback Natty parser. |

### 3. Application Layer – DTOs

| File | Vai trò |
|------|---------|
| `application/chat/dto/request/ChatRequest.java` | `{ message, conversationId }` |
| `application/chat/dto/request/CreateConversationRequest.java` | `{ title }` |
| `application/chat/dto/request/BookScheduleRequest.java` | `{ title, startTime, endTime, taskId, timezone }` |
| `application/chat/dto/response/ChatResponse.java` | `{ response, conversationId }` |
| `application/chat/dto/response/ConversationDetailResponse.java` | `{ id, title, messages[] }` |
| `application/chat/dto/response/MessageResponse.java` | `{ id, role, content, createdAt }` |
| `application/chat/dto/response/BookScheduleResult.java` | `{ success, status, scheduleId, message, startTime, endTime }` |

### 4. Infrastructure Layer – AI Config

| File | Vai trò |
|------|---------|
| `infrastructure/ai/config/AiConfig.java` | **Khởi tạo Gemini model** dùng `GoogleAiGeminiChatModel` (langchain4j-google-ai-gemini) với API key từ `app.ai.gemini.api-key`. Tạo bean `SchedulerAssistant` qua `AiServices.builder()`. |
| `infrastructure/ai/config/ChatMemoryConfig.java` | Tạo `ChatMemoryProvider` dùng `MessageWindowChatMemory` (max 20 messages). Load lịch sử từ DB để khôi phục conversation. |
| `infrastructure/ai/assistant/SchedulerAssistant.java` | **Interface AI Agent** – `@SystemMessage` định nghĩa rules (booking, free-slot, output). Method: `chat(@MemoryId, @UserMessage, @V("currentDate"))` → String. |

### 5. Infrastructure Layer – Tools (AI Tool Functions)

| File | Vai trò |
|------|---------|
| `infrastructure/ai/tools/ScheduleTools.java` | **@Tool functions** mà Gemini có thể gọi: `findFreeSlots(date, durationMinutes)` và `bookSchedule(title, startTime, endTime, taskId)`. Xác thực user từ JWT. Format response JSON string. |
| `infrastructure/ai/tools/TaskTools.java` | File rỗng, chưa triển khai. |

### 6. Infrastructure Layer – Repositories

| File | Vai trò |
|------|---------|
| `infrastructure/repository/ConversationRepository.java` | JPA repository: tìm conversation theo userId (desc), tìm theo id + userId. |
| `infrastructure/repository/MessageRepository.java` | JPA repository: tìm messages theo conversationId (asc), xóa theo conversationId. |

### 7. Domain Layer

| File | Vai trò |
|------|---------|
| `domain/entity/Conversation.java` | Entity: `id, userId, title, createdAt, messages[]`. |
| `domain/entity/Message.java` | Entity: `id, conversation, role (USER/ASSISTANT/SYSTEM/TOOL), content, createdAt`. |
| `domain/enums/MessageRole.java` | Enum: `USER, ASSISTANT, SYSTEM, TOOL`. |

### 8. External Layer (không liên quan AI nhưng cùng package)

| File | Vai trò |
|------|---------|
| `external/EmailServiceImpl.java` | Gửi email welcome (mock, sleep 3s). |

---

## Workflow chi tiết (Chat → AI → Tool → DB)

```
POST /api/v1/chat/{conversationId}
  Body: { "message": "ngày mai tôi có rảnh không?" }
  Header: Authorization: Bearer <JWT>
```

**Bước 1 – ChatController**
- Giải mã JWT → `userId`
- Gọi `chatService.chat(userId, conversationId, message)`

**Bước 2 – ChatApplicationService**
- Lưu message USER vào DB (`conversation_id, role=USER, content, created_at`)
- Lấy user + timezone → tính `currentDate` (vd: `2026-06-02`)
- Gọi `DateResolver.resolveDate(message)` để log date (nếu parse được)
- Gọi `assistant.chat(conversationId, message, currentDate)` → AI trả lời
- Lưu message ASSISTANT vào DB
- Trả response về controller

**Bước 3 – SchedulerAssistant (AI Agent)**
- `@SystemMessage` định nghĩa rules cho Gemini
- Gemini nhận prompt + `currentDate` + lịch sử (từ ChatMemory)
- Nếu cần tra cứu: Gemini gọi tool `findFreeSlots("ngày mai", 60)`
- Nếu cần tạo lịch: Gemini gọi tool `bookSchedule(...)` sau khi hỏi đủ thông tin

**Bước 4 – ScheduleTools (Tool Execution)**
- `findFreeSlots`: JWT → userId → `DateResolver.resolveDate("ngày mai")` → `LocalDate` → `scheduleService.findFreeSlots()` → trả về JSON slots
- `bookSchedule`: JWT → userId → parse ISO datetime → `scheduleService.createSchedule()` → trả về JSON kết quả

**Bước 5 – Gemini trả lời**
- AI tổng hợp kết quả từ tool → trả về text response
- Response được lưu vào DB + gửi về client

---

## Config AI

```yaml
app:
  ai:
    gemini:
      api-key: ${GEMINI_API_KEY}    # key trực tiếp từ Google AI Studio
      model: gemini-2.5-flash        # dùng gemini-2.5-flash (local) / gemini-2.5-flash-lite (main)
```

Dependency trong `pom.xml`:
```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-google-ai-gemini</artifactId>
    <version>0.36.2</version>
</dependency>
```

Khởi tạo ở `AiConfig.java`:
```java
GoogleAiGeminiChatModel.builder()
    .apiKey(apiKey)
    .modelName(modelName)
    .temperature(0.2)
    .logRequestsAndResponses(true)
    .build();
```

Dùng `AiServices.builder(SchedulerAssistant.class).chatLanguageModel(model).tools(scheduleTool).chatMemoryProvider(chatMemoryProvider).build()` để tạo agent.

---

## ChatMemory (Lưu lịch sử hội thoại)

- `ChatMemoryConfig.java` tạo `ChatMemoryProvider` với `MessageWindowChatMemory` giới hạn 20 messages
- Khi có request mới: load messages từ DB (`MessageRepository.findByConversationIdOrderByIdAsc`) → seed vào memory
- Memory được cache trong `ConcurrentHashMap` theo `conversationId`
