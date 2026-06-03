# Công Nghệ & Workflow Dự Án

## Tổng quan

**Intelligent Scheduling Assistant** — Hệ thống quản lý lịch trình thông minh với AI, real-time notification qua WebSocket STOMP.

---

## Công Nghệ Sử Dụng

| Layer | Công nghệ | Version | Mục đích |
|-------|-----------|---------|----------|
| **Ngôn ngữ** | Java | 21 | Core |
| **Framework** | Spring Boot | 3.4.5 | Backend |
| **Database** | PostgreSQL | 15 | Dữ liệu chính |
| **Cache / Session** | Redis | 7 | Session, cache |
| **ORM** | Spring Data JPA / Hibernate | 6.x | Truy vấn DB |
| **Security** | Spring Security + OAuth2 Resource Server | 6.x | JWT auth |
| **JWT** | spring-security-oauth2-jose | — | Token |
| **WebSocket** | spring-boot-starter-websocket | — | STOMP real-time |
| **AI** | LangChain4j + Gemini API | 0.36.2 | Xử lý ngôn ngữ tự nhiên |
| **Scheduling** | Spring `@Scheduled` | — | Job định kỳ |
| **Async** | Spring `@Async` / `TaskScheduler` | — | Đa luồng |
| **Build** | Maven | — | Build & dependency |
| **Container** | Docker Compose | 3.8 | PostgreSQL + Redis + pgAdmin |
| **Lombok** | Project Lombok | — | Giảm boilerplate |
| **Validation** | spring-boot-starter-validation | — | Bean validation |
| **Natty** | com.joestelmach:natty | 0.13 | Parse ngày tháng NLP |

---

## Kiến Trúc (Clean Architecture)

```
┌─────────────────────────────────────────────────┐
│              presentation                        │
│  (Controllers, DTOs, WebSocket, Advice)         │
├─────────────────────────────────────────────────┤
│              application                         │
│  (Services, DTOs, Mappers — orchestration)       │
├─────────────────────────────────────────────────┤
│              domain                               │
│  (Entities, Enums, Exceptions — business logic)  │
├─────────────────────────────────────────────────┤
│              infrastructure                      │
│  (JPA, Redis, Security, AI, Scheduler, WS)       │
└─────────────────────────────────────────────────┘
```

---

## Notification Workflow

### Kiến trúc tổng thể

```
┌──────────────────┐     ┌───────────────────┐     ┌─────────────────┐
│  ReminderEnqueue │ ──> │  Notification     │ ──> │  WebSocket      │
│  Job (60s)       │     │  SenderJob (10s)  │     │  STOMP Push     │
│                  │     │                   │     │                 │
│  Tạo notification │     │  Claim + Publish  │     │  /user/queue/   │
│  (scheduledAt)   │     │  + MarkAsSent     │     │  notifications  │
└──────────────────┘     └───────────────────┘     └────────┬────────┘
                                                             │
                                                    ┌────────v────────┐
                                                    │  REST API       │
                                                    │  GET /api/v1/   │
                                                    │  notifications  │
                                                    │  (fallback)     │
                                                    └─────────────────┘
```

### Chi tiết các bước

#### Bước 1: ReminderEnqueueJob (1 phút 1 lần)

```
@Scheduled(fixedDelayString = "PT1M")
ReminderEnqueueJob.enqueue15mReminders()

  1. now = UTC now
  2. from = now + 14 phút
  3. to   = now + 17 phút
  4. Tìm schedule PLANNED, chưa bị xóa, chưa có REMINDER_15M notification
     └── ScheduleRepository.findSchedulesNeedReminder(from, to)
  5. Với mỗi schedule:
     └── NotificationServiceImpl.enqueueReminder15m(userId, scheduleId, startTime, title)
         ├── scheduledAt = startTime - 15 phút (UTC)
         ├── Dedup: kiểm tra notification đã tồn tại chưa
         └── INSERT notification (sentAt = NULL, lastAttemptAt = NULL, retryCount = 0)
```

#### Bước 2: NotificationSenderJob (10 giây 1 lần)

```
@Scheduled(fixedDelayString = "PT10S")
NotificationSenderJob.sendPending()
  └── NotificationSenderServiceImpl.sendDueNotifications()

  Phase 1 — Fresh notifications (chưa từng attempt):
    ├── findPendingToSend(now, 200)
    │   └── WHERE scheduledAt <= now
    │       AND sentAt IS NULL
    │       AND lastAttemptAt IS NULL
    │
    └── processNotifications(list, now)
        └── Với mỗi notification (có claimAttempt):

  Phase 2 — Retry notifications (đã attempt, retry vô hạn, cách nhau 30s):
    ├── retryAfter = now - 30s
    ├── findPendingRetry(retryAfter, 200)
    │   └── WHERE sentAt IS NULL
    │       AND lastAttemptAt IS NOT NULL
    │       AND lastAttemptAt < retryAfter
    │
    └── processNotifications(list, now) (xử lý giống Phase 1)
```

#### processNotifications

```
claimAttempt(id, now)
  ├── Atomically: UPDATE retryCount++, lastAttemptAt=now
  ├── WHERE id=? AND sentAt IS NULL
  └── Nếu không claim được → skip (notification đã bị xử lý bởi thread khác)

NotificationPayload = { id, type, content, scheduleId, scheduledAt }

publishToUser(userId.toString(), payload)
  ├── SimpUserRegistry.getUser(userId)
  │   ├── NULL (user offline)
  │   │   └── return false → KHÔNG markAsSent → retry sau 30s
  │   └── FOUND (user online)
  │       └── SimpMessagingTemplate.convertAndSendToUser()
  │           └── /user/queue/notifications
  │           └── return true
  │
  └── Nếu push thành công:
      └── markAsSent(id, now) → UPDATE sentAt=now WHERE sentAt IS NULL
```

### Bước 3: Frontend nhận notification

```
Client kết nối WebSocket:
  ws://host/ws

STOMP CONNECT headers:
  Authorization: Bearer <jwt>

Subscribe:
  /user/queue/notifications

Nhận message:
  { id, type, content, scheduleId, scheduledAt }
```

### REST API Fallback

```
Khi reload page:
  GET /api/v1/notifications?limit=50
  Authorization: Bearer <jwt>

  → Trả về tất cả notification của user (đã gửi và chưa gửi)

Đánh dấu đã đọc:
  PATCH /api/v1/notifications/{id}/read
```

---

## Luồng Retry

```
Attempt 1: claimAttempt → push fail (user offline) → retryCount=1, lastAttemptAt=T
  └── 30s không được retry

Attempt 2: (T+40s) findPendingRetry → claimAttempt → push fail → retryCount=2
    ...

Khi user online bất kỳ lúc nào:
    findPendingRetry → claimAttempt → publishToUser → SUCCESS → markAsSent ✅
```

---

## Database Schema (Notifications)

```sql
CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         UUID NOT NULL,
    schedule_id     BIGINT,
    type            VARCHAR(20),  -- REMINDER_15M, REMINDER
    content         TEXT NOT NULL,
    is_read         BOOLEAN DEFAULT FALSE,
    scheduled_at    TIMESTAMPTZ NOT NULL,   -- Thời điểm dự kiến gửi
    sent_at         TIMESTAMPTZ,             -- NULL = chưa gửi
    created_at      TIMESTAMPTZ,
    retry_count     INTEGER DEFAULT 0,
    last_attempt_at TIMESTAMPTZ              -- Lần claim gần nhất
);
```

---

## Endpoints

| Method | Path | Auth | Mô tả |
|--------|------|------|-------|
| `GET` | `/api/v1/notifications` | JWT | Lấy danh sách notification |
| `PATCH` | `/api/v1/notifications/{id}/read` | JWT | Đánh dấu đã đọc |
| WebSocket | `/ws` | STOMP + JWT | Real-time push |

---

## Các Job Định Kỳ

| Job | Interval | Mô tả |
|-----|----------|-------|
| `ReminderEnqueueJob` | 60s | Tạo notification REMINDER_15M cho schedule sắp diễn ra |
| `NotificationSenderJob` | 10s | Push notification đến hạn qua WebSocket |

---

## Cấu Hình WebSocket STOMP

```java
Endpoint:              /ws
Broker prefix:         /queue           -- Simple in-memory broker
User destination:      /user            -- /user/queue/notifications
Application prefix:    /app
Auth interceptor:      WsAuthChannelInterceptor
  └── Đọc JWT từ header "Authorization" trong STOMP CONNECT
  └── Gán Principal = userId (UUID)
```

---

## File Liên Quan

### Core Notification
| File | Layer | Vai trò |
|------|-------|---------|
| `Notification.java` | domain | Entity |
| `NotificationType.java` | domain | Enum: REMINDER_15M, REMINDER |
| `NotificationPayload.java` | application | DTO push WebSocket |
| `NotificationService.java` | application | Interface: enqueueReminder15m |
| `NotificationSenderService.java` | application | Interface: sendDueNotifications |
| `NotificationServiceImpl.java` | application | Tạo notification entity |
| `NotificationSenderServiceImpl.java` | application | Xử lý claim → push → markSent |
| `NotificationRepository.java` | infrastructure | Repository interface |
| `NotificationRepositoryImpl.java` | infrastructure | Impl (delegate JPA) |
| `SpringDataNotificationJpaRepository.java` | infrastructure | JPA queries |
| `NotificationController.java` | presentation | REST API |

### WebSocket
| File | Layer | Vai trò |
|------|-------|---------|
| `WebSocketConfig.java` | infrastructure | STOMP endpoint + broker |
| `WsAuthChannelInterceptor.java` | infrastructure | JWT auth trên CONNECT |
| `NotificationWsPublisher.java` | infrastructure | Push notification qua STOMP |

### Scheduler
| File | Layer | Vai trò |
|------|-------|---------|
| `ReminderEnqueueJob.java` | infrastructure | Tạo reminder mỗi 60s |
| `NotificationSenderJob.java` | infrastructure | Push notification mỗi 10s |
| `ScheduleConfig.java` | infrastructure | Thread pool 10 cho scheduler |

### Config
| File | Layer | Vai trò |
|------|-------|---------|
| `AsyncConfig.java` | infrastructure | Bật @Async |
| `SecurityConfig.java` | infrastructure | Permit /ws/** |
