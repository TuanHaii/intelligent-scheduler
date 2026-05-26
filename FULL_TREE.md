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
|   PROJECT_STRUCTURE.md
|   README.md
|   review.md
|
+---.idea
|       .gitignore
|       compiler.xml
|       copilotDiffState.xml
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
|                       |   |           EmailService.java
|                       |   |
|                       |   \---user
|                       |       +---dto
|                       |       |       UpdatePreferencesRequest.java
|                       |       |       UserProfileResponse.java
|                       |       |
|                       |       +---mapper
|                       |       |       UserMapper.java
|                       |       |
|                       |       \---service
|                       |           |   UserService.java
|                       |           |
|                       |           \---impl
|                       |                   UserServiceImpl.java
|                       |                   UserServiceImplTest.java
|                       |
|                       +---domain
|                       |   +---entity
|                       |   |       RefreshToken.java
|                       |   |       Schedule.java
|                       |   |       Task.java
|                       |   |       User.java
|                       |   |
|                       |   +---enums
|                       |   |       Priority.java
|                       |   |       RecurrenceType.java
|                       |   |       ScheduleStatus.java
|                       |   |       SenderType.java
|                       |   |       TaskStatus.java
|                       |   |
|                       |   \---exception
|                       +---infrastructure
|                       |   +---config
|                       |   |       AsyncConfig.java
|                       |   |
|                       |   +---external
|                       |   |       EmailServiceImpl.java
|                       |   |
|                       |   +---persistence
|                       |   \---security
|                       |           JwtConfig.java
|                       |           jwtProvider.java
|                       |           SecurityConfig.java
|                       |
|                       +---presentation
|                       |   +---advice
|                       |   |       GlobalExceptionHandler.java
|                       |   |
|                       |   +---controller
|                       |   |       AuthController.java
|                       |   |       UserControlelr.java
|                       |   |
|                       |   \---websocket
|                       \---repository
|                               RefreshTokenRepository.java
|                               UserRepository.java
|
\---target
    +---classes
    |   |   application.yml
    |   |
    |   \---com
    |       \---example
    |           \---intelligent_scheduler
    |               |   IntelligentSchedulerApplication.class
    |               |
    |               +---application
    |               |   +---auth
    |               |   |   +---dto
    |               |   |   |       LoginRequest.class
    |               |   |   |       RegisterRequest.class
    |               |   |   |       TokenResponse.class
    |               |   |   |
    |               |   |   \---service
    |               |   |       |   AuthService.class
    |               |   |       |
    |               |   |       \---impl
    |               |   |               AuthServiceImpl.class
    |               |   |
    |               |   +---chat
    |               |   |   \---service
    |               |   |           ChatService.class
    |               |   |
    |               |   +---common
    |               |   |   +---dto
    |               |   |   |       ErrorResponse.class
    |               |   |   |
    |               |   |   \---service
    |               |   |           ActivityLogService.class
    |               |   |           EmailService.class
    |               |   |
    |               |   +---schedule
    |               |   |   +---dto
    |               |   |   |       ScheduleRequest.class
    |               |   |   |       ScheduleResponse.class
    |               |   |   |       ScheduleUpdateRequest.class
    |               |   |   |       TimeSlot.class
    |               |   |   |
    |               |   |   +---mapper
    |               |   |   |       ScheduleMapper.class
    |               |   |   |
    |               |   |   \---service
    |               |   |       |   ScheduleService.class
    |               |   |       |
    |               |   |       \---impl
    |               |   |               ScheduleServiceImpl.class
    |               |   |
    |               |   +---task
    |               |   |   +---dto
    |               |   |   |       TaskRequest.class
    |               |   |   |       TaskResponse.class
    |               |   |   |
    |               |   |   +---mapper
    |               |   |   |       TaskMapper.class
    |               |   |   |
    |               |   |   \---service
    |               |   |       |   TaskService.class
    |               |   |       |
    |               |   |       \---impl
    |               |   |               TaskServiceImpl.class
    |               |   |
    |               |   \---user
    |               |       +---dto
    |               |       |       UpdatePreferencesRequest.class
    |               |       |       UserPreferencesResponse.class
    |               |       |       UserProfileResponse.class
    |               |       |
    |               |       +---mapper
    |               |       |       UserMapper.class
    |               |       |
    |               |       \---service
    |               |           |   UserService.class
    |               |           |
    |               |           \---impl
    |               |                   UserServiceImpl.class
    |               |
    |               +---domain
    |               |   +---entity
    |               |   |       RefreshToken$RefreshTokenBuilder.class
    |               |   |       RefreshToken.class
    |               |   |       Schedule$ScheduleBuilder.class
    |               |   |       Schedule.class
    |               |   |       Task$TaskBuilder.class
    |               |   |       Task.class
    |               |   |       User$UserBuilder.class
    |               |   |       User.class
    |               |   |
    |               |   \---enums
    |               |           Priority.class
    |               |           RecurrenceType.class
    |               |           ScheduleStatus.class
    |               |           ScheduleType.class
    |               |           SenderType.class
    |               |           TaskStatus.class
    |               |
    |               +---infrastructure
    |               |   +---ai
    |               |   |   |   GeminiAssistant.class
    |               |   |   |   LangChainChatServiceImpl.class
    |               |   |   |   ScheduleTool.class
    |               |   |   |
    |               |   |   \---config
    |               |   |           AiConfig.class
    |               |   |
    |               |   +---config
    |               |   |       AiToolsConfig$FreeSlotRequest.class
    |               |   |       AiToolsConfig.class
    |               |   |       AsyncConfig.class
    |               |   |
    |               |   +---external
    |               |   |       EmailServiceImpl.class
    |               |   |
    |               |   \---security
    |               |           JwtConfig.class
    |               |           jwtProvider.class
    |               |           SecurityConfig.class
    |               |
    |               +---presentation
    |               |   +---advice
    |               |   |       GlobalExceptionHandler.class
    |               |   |
    |               |   \---controller
    |               |           AuthController.class
    |               |           ChatController.class
    |               |           ScheduleController.class
    |               |           TaskController.class
    |               |           UserControlelr.class
    |               |
    |               \---repository
    |                       RefreshTokenRepository.class
    |                       ScheduleRepository.class
    |                       TaskRepository.class
    |                       UserRepository.class
    |
    +---generated-sources
    |   \---annotations
    +---generated-test-sources
    |   \---test-annotations
    +---maven-status
    |   \---maven-compiler-plugin
    |       +---compile
    |       |   \---default-compile
    |       |           createdFiles.lst
    |       |           inputFiles.lst
    |       |
    |       \---testCompile
    |           \---default-testCompile
    |                   createdFiles.lst
    |                   inputFiles.lst
    |
    +---surefire-reports
    |       2026-05-23T22-35-04_397.dumpstream
    |       2026-05-23T22-40-54_309.dumpstream
    |       com.example.intelligent_scheduler.application.user.service.impl.UserServiceImplTest.txt
    |       com.example.intelligent_scheduler.IntelligentSchedulerApplicationTests.txt
    |       TEST-com.example.intelligent_scheduler.application.user.service.impl.UserServiceImplTest.xml
    |       TEST-com.example.intelligent_scheduler.IntelligentSchedulerApplicationTests.xml
    |
    \---test-classes
        \---com
            \---example
                \---intelligent_scheduler
                    |   IntelligentSchedulerApplicationTests.class
                    |
                    +---application
                    |   +---auth
                    |   |   +---dto
                    |   |   |       LoginRequest.class
                    |   |   |       RegisterRequest.class
                    |   |   |       TokenResponse.class
                    |   |   |
                    |   |   \---service
                    |   |       |   AuthService.class
                    |   |       |
                    |   |       \---impl
                    |   |               AuthServiceImpl.class
                    |   |
                    |   +---common
                    |   |   +---dto
                    |   |   |       ErrorResponse.class
                    |   |   |
                    |   |   \---service
                    |   |           ActivityLogService.class
                    |   |           EmailService.class
                    |   |
                    |   \---user
                    |       +---dto
                    |       |       UpdatePreferencesRequest.class
                    |       |       UserProfileResponse.class
                    |       |
                    |       +---mapper
                    |       |       UserMapper.class
                    |       |
                    |       \---service
                    |           |   UserService.class
                    |           |
                    |           \---impl
                    |                   UserServiceImpl.class
                    |                   UserServiceImplTest.class
                    |
                    +---domain
                    |   +---entity
                    |   |       RefreshToken$RefreshTokenBuilder.class
                    |   |       RefreshToken.class
                    |   |       Schedule$ScheduleBuilder.class
                    |   |       Schedule.class
                    |   |       Task$TaskBuilder.class
                    |   |       Task.class
                    |   |       User$UserBuilder.class
                    |   |       User.class
                    |   |
                    |   \---enums
                    |           Priority.class
                    |           RecurrenceType.class
                    |           ScheduleStatus.class
                    |           SenderType.class
                    |           TaskStatus.class
                    |
                    +---infrastructure
                    |   +---config
                    |   |       AsyncConfig.class
                    |   |
                    |   +---external
                    |   |       EmailServiceImpl.class
                    |   |
                    |   +---persistence
                    |   \---security
                    |           JwtConfig.class
                    |           jwtProvider.class
                    |           SecurityConfig.class
                    |
                    +---presentation
                    |   +---advice
                    |   |       GlobalExceptionHandler.class
                    |   |
                    |   \---controller
                    |           AuthController.class
                    |           UserControlelr.class
                    |
                    \---repository
                            RefreshTokenRepository.class
                            UserRepository.class

