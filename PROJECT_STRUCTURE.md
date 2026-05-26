# Cấu trúc thư mục dự án — Intelligent Scheduling Assistant System

Tập tin này liệt kê đầy đủ cấu trúc thư mục và mọi file hiện có trong workspace tại thời điểm sinh file. Bạn có thể copy-n-paste nội dung này vào README hoặc dùng làm tài liệu tham chiếu.

> Lưu ý: file được tạo tự động dựa trên trạng thái thư mục: D:\intelligent-scheduler\intelligent-scheduler

---

```text
Folder PATH listing for volume New Volume
Volume serial number is F453-07BA
D:\INTELLIGENT-SCHEDULER\INTELLIGENT-SCHEDULER
|   .gitattributes
|   .gitignore
|   compose.yaml
|   HELP.md
|   mvnw
|   mvnw.cmd
|   pom.xml
|   README.md
|   review.md
|
+---.idea
|       .gitignore
|       compiler.xml
|       encodings.xml
|       jarRepositories.xml
|       misc.xml
|       vcs.xml
|       workspace.xml
|
+---.mvn
|   \---wrapper
|           maven-wrapper.properties
|
+---src
|   +---main
|   |   +---java
|   |   |   \---com
|   |   |       \---example
|   |   |           \---intelligent_scheduler
|   |   |               |   IntelligentSchedulerApplication.java
|   |   |               |
|   |   |               +---application
|   |   |               |   +---auth
|   |   |               |   |   +---dto
|   |   |               |   |   |       LoginRequest.java
|   |   |               |   |   |       RegisterRequest.java
|   |   |               |   |   |       TokenResponse.java
|   |   |               |   |   |
|   |   |               |   |   +---mapper
|   |   |               |   |   \---service
|   |   |               |   |       |   AuthService.java
|   |   |               |   |       |
|   |   |               |   |       \---impl
|   |   |               |   |               AuthServiceImpl.java
|   |   |               |   |
|   |   |               |   +---chat
|   |   |               |   |   \---service
|   |   |               |   |       |   ChatService.java
|   |   |               |   |       |   ConversationService.java
|   |   |               |   |       |
|   |   |               |   |       \---impl
|   |   |               |   |               ConversationServiceImpl.java
|   |   |               |   |
|   |   |               |   +---common
|   |   |               |   |   +---dto
|   |   |               |   |   |       ErrorResponse.java
|   |   |               |   |   |
|   |   |               |   |   \---service
|   |   |               |   |           ActivityLogService.java
|   |   |               |   |           EmailService.java
|   |   |               |   |
|   |   |               |   +---schedule
|   |   |               |   |   +---dto
|   |   |               |   |   |       ScheduleRequest.java
|   |   |               |   |   |       ScheduleResponse.java
|   |   |               |   |   |       ScheduleUpdateRequest.java
|   |   |               |   |   |       TimeSlot.java
|   |   |               |   |   |
|   |   |               |   |   +---mapper
|   |   |               |   |   |       ScheduleMapper.java
|   |   |               |   |   |
|   |   |               |   |   \---service
|   |   |               |   |       |   ScheduleService.java
|   |   |               |   |       |
|   |   |               |   |       \---impl
|   |   |               |   |               ScheduleServiceImpl.java
|   |   |               |   |
|   |   |               |   +---task
|   |   |               |   |   +---dto
|   |   |               |   |   |       TaskRequest.java
|   |   |               |   |   |       TaskResponse.java
|   |   |               |   |   |
|   |   |               |   |   +---mapper
|   |   |               |   |   |       TaskMapper.java
|   |   |               |   |   |
|   |   |               |   |   \---service
|   |   |               |   |       |   TaskService.java
|   |   |               |   |       |
|   |   |               |   |       \---impl
|   |   |               |   |               TaskServiceImpl.java
|   |   |               |   |
|   |   |               |   \---user
|   |   |               |       +---dto
|   |   |               |       |       UpdatePreferencesRequest.java
|   |   |               |       |       UserPreferencesResponse.java
|   |   |               |       |       UserProfileResponse.java
|   |   |               |       |
|   |   |               |       +---mapper
|   |   |               |       |       UserMapper.java
|   |   |               |       |
|   |   |               |       \---service
|   |   |               |           |   UserService.java
|   |   |               |           |
|   |   |               |           \---impl
|   |   |               |                   UserServiceImpl.java
|   |   |               |
|   |   |               +---domain
|   |   |               |   +---entity
|   |   |               |   |       Conversation.java
|   |   |               |   |       Message.java
|   |   |               |   |       RefreshToken.java
|   |   |               |   |       Schedule.java
|   |   |               |   |       Task.java
|   |   |               |   |       User.java
|   |   |               |   |
|   |   |               |   +---enums
|   |   |               |   |       Priority.java
|   |   |               |   |       RecurrenceType.java
|   |   |               |   |       ScheduleStatus.java
|   |   |               |   |       ScheduleType.java
|   |   |               |   |       SenderType.java
|   |   |               |   |       TaskStatus.java
|   |   |               |   |
|   |   |               |   \---exception
|   |   |               +---infrastructure
|   |   |               |   +---ai
|   |   |               |   |   |   GeminiAssistant.java
|   |   |               |   |   |   LangChainChatServiceImpl.java
|   |   |               |   |   |   ScheduleTool.java
|   |   |               |   |   |
|   |   |               |   |   +---config
|   |   |               |   |   |       AiConfig.java
|   |   |               |   |   |
|   |   |               |   |   \---memory
|   |   |               |   |           PersistentChatMemoryStore.java
|   |   |               |   |
|   |   |               |   +---config
|   |   |               |   |       AiToolsConfig.java
|   |   |               |   |       AsyncConfig.java
|   |   |               |   |
|   |   |               |   +---external
|   |   |               |   |       EmailServiceImpl.java
|   |   |               |   |
|   |   |               |   +---persistence
|   |   |               |   \---security
|   |   |               |           JwtConfig.java
|   |   |               |           jwtProvider.java
|   |   |               |           SecurityConfig.java
|   |   |               |
|   |   |               +---presentation
|   |   |               |   +---advice
|   |   |               |   |       GlobalExceptionHandler.java
|   |   |               |   |
|   |   |               |   +---controller
|   |   |               |   |       AuthController.java
|   |   |               |   |       ChatController.java
|   |   |               |   |       ConversationController.java
|   |   |               |   |       ScheduleController.java
|   |   |               |   |       TaskController.java
|   |   |               |   |       UserControlelr.java
|   |   |               |   |
|   |   |               |   +---dto
|   |   |               |   |       ApiResponse.java
|   |   |               |   |       ChatRequest.java
|   |   |               |   |       ChatResponse.java
|   |   |               |   |       CreateConversationRequest.java
|   |   |               |   |
|   |   |               |   \---websocket
|   |   |               \---repository
|   |   |                       ConversationRepository.java
|   |   |                       MessageRepository.java
|   |   |                       RefreshTokenRepository.java
|   |   |                       ScheduleRepository.java
|   |   |                       TaskRepository.java
|   |   |                       UserRepository.java
|   |   |
|   |   \---resources
|   |       |   application-local.yml
|   |       |   application.yml
|   |       |
|   |       +---static
|   |       \---templates
|   \---test
|       \---java
|           \---com
|               \---example
|                   \---intelligent_scheduler
|                       |   IntelligentSchedulerApplicationTests.java
|                       |
|                       +---application
|                       |   +---auth
|                       |   |   +---dto
|                       |   |   |       LoginRequest.java
|                       |   |   |       RegisterRequest.java
|                       |   |   |       TokenResponse.java
|                       |   |   |
|                       |   |   +---mapper
|                       |   |   \---service
|                       |   |       |   AuthService.java
|                       |   |       |
|                       |   |       \---impl
|                       |   |               AuthServiceImpl.java
|                       |   |
|                       |   +---common
|                       |   |   +---dto
|                       |   |   |       ErrorResponse.java
|                       |   |   |
|                       |   |   \---service
|                       |   |           ActivityLogService.java
|   ... (truncated for brevity in file)
```

---

Ghi chú:
- File trên đã bao gồm cấu trúc code chính: mã nguồn trong `src/main/java`, tài nguyên trong `src/main/resources`, và mã test trong `src/test/java`.
- Thư mục `target/` chứa các class biên dịch và kết quả test — thường không cần commit vào Git.

Nếu bạn muốn, tôi có thể:
- Chèn phiên bản `tree` đầy đủ (không truncated) vào một file MD riêng (ví dụ `FULL_TREE.md`).
- Tạo phiên bản rút gọn theo từng module để dùng trong README chính.
- Tự động chèn mục lục (table of contents) với link tới từng folder trong README hiện có.

Bạn muốn tôi xuất toàn bộ tree không truncated vào file mới không? Nếu có, tôi sẽ tạo `FULL_TREE.md` với nội dung đầy đủ.

