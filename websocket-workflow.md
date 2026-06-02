# WebSocket Workflow

## Kiến trúc tổng quan

Công nghệ: **STOMP over WebSocket** (`spring-websocket`), Simple Broker.

```
Client (Frontend)                    Backend
      │                                 │
      │── STOMP CONNECT (JWT) ──────────→│  WsAuthChannelInterceptor
      │                                  │  decode JWT → set Principal = userId
      │                                  │
      │←── CONNECTED ────────────────────│
      │                                  │
      │── SUBSCRIBE /user/queue/... ────→│  User destination (tự động mapping userId)
      │                                  │
      │                                  │  [Khi có event]
      │←── MESSAGE /user/{id}/queue/... ─│  ScheduleWsPublisher / NotificationWsPublisher
```

Có **2 WebSocket publisher** độc lập:

| Publisher | Topic | Payload | Trigger |
|-----------|-------|---------|---------|
| `ScheduleWsPublisher` | `/user/queue/schedules/update` | `ScheduleCreatedPayload` | Khi AI tạo schedule mới |
| `NotificationWsPublisher` | `/user/queue/notifications` | `NotificationPayload` | Khi reminder đến hạn (cách 10s kiểm tra) |

---

## Danh sách file theo layer

### 1. WebSocket Config

| File | Vai trò |
|------|---------|
| `infrastructure/websocket/WebSocketConfig.java` | Cấu hình STOMP endpoint `/ws`, SimpleBroker `/queue`, user prefix `/user`, app prefix `/app`. Inject auth interceptor. |
| `infrastructure/websocket/WsAuthChannelInterceptor.java` | Intercept STOMP CONNECT, đọc header `Authorization: Bearer <token>`, decode JWT, gán `Principal = userId` (UUID string) cho session. |

### 2. WebSocket Publishers

| File | Vai trò |
|------|---------|
| `infrastructure/websocket/ScheduleWsPublisher.java` | Push `ScheduleCreatedPayload` (`type, scheduleId, title, startTime, endTime`) đến `/user/{userId}/queue/schedules/update`. |
| `infrastructure/websocket/NotificationWsPublisher.java` | Push `NotificationPayload` (`id, type, content, scheduleId, scheduledAt`) đến `/user/{userId}/queue/notifications`. Kiểm tra user có connected không trước khi push. |

### 3. Domain Events & Listeners

| File | Vai trò |
|------|---------|
| `domain/event/ScheduleCreatedEvent.java` | `ApplicationEvent` chứa `scheduleId, userId, title, startTime, endTime`. Được publish sau khi schedule được tạo vào DB. |
| `infrastructure/listener/ScheduleCreatedEventListener.java` | `@EventListener` nhận `ScheduleCreatedEvent` → gọi `ScheduleWsPublisher.publishScheduleCreated()`. |

### 4. Trigger Sources

| File | Vai trò |
|------|---------|
| `application/schedule/service/impl/ScheduleServiceImpl.java` (line 106) | `publisher.publishEvent(new ScheduleCreatedEvent(...))` sau khi `scheduleRepository.save()`. |
| `application/notification/service/impl/NotificationSenderServiceImpl.java` (line 67) | Gọi `wsPublisher.publishToUser()` sau khi claim notification từ DB. |
| `infrastructure/scheduler/ReminderEnqueueJob.java` | `@Scheduled(PT1M)` tìm schedule gần đến giờ, tạo Notification entity DB. |
| `infrastructure/scheduler/NotificationSenderJob.java` | `@Scheduled(PT10S)` gọi `sendDueNotifications()` → push WS. |

### 5. DTOs

| File | Vai trò |
|------|---------|
| `ScheduleWsPublisher.ScheduleCreatedPayload` (inner class) | `{ type, scheduleId, title, startTime, endTime }` |
| `application/notification/dto/NotificationPayload.java` | `{ id, type, content, scheduleId, scheduledAt }` |

---

## Workflow 1: Schedule Created (AI tạo lịch → WebSocket)

```
User message → ChatController → ChatApplicationService → SchedulerAssistant (Gemini)
                                                              │
                                                    ScheduleTools.bookSchedule()
                                                              │
                                                    ScheduleServiceImpl.createSchedule()
                                                              │
                                                    ┌─────────┴──────────┐
                                                    │ 1. Save to DB      │
                                                    │ 2. publishEvent()  │
                                                    └─────────┬──────────┘
                                                              │
                                              ScheduleCreatedEvent
                                                              │
                                              ScheduleCreatedEventListener
                                                              │
                                              ScheduleWsPublisher
                                                              │
                                        template.convertAndSendToUser(
                                            userId,
                                            "/queue/schedules/update",
                                            ScheduleCreatedPayload{...}
                                        )
                                                              │
                                        ┌─────────────────────┴──────────────────┐
                                        │  STOMP frame:                          │
                                        │  destination: /user/{id}/queue/        │
                                        │               schedules/update         │
                                        │  payload:                              │
                                        │  {                                     │
                                        │    "type": "schedule-created",         │
                                        │    "scheduleId": 123,                  │
                                        │    "title": "Họp nhóm",                │
                                        │    "startTime": "2026-06-02T09:00:00   │
                                        │                  +07:00",              │
                                        │    "endTime": "2026-06-02T10:00:00     │
                                        │                +07:00"                 │
                                        │  }                                     │
                                        └────────────────────────────────────────┘
```

**Client subscribe**: `STOMP.subscribe('/user/queue/schedules/update')`

---

## Workflow 2: Notification Reminder (Reminder đến hạn → WebSocket)

```
ReminderEnqueueJob (chạy mỗi 1 phút)
  │
  │ query schedule có startTime BETWEEN now+14min AND now+17min
  │
  └→ notificationService.enqueueReminder15m()
       │
       │ tạo Notification entity:
       │   userId, scheduleId, type=REMINDER_15M, content=..., sentAt=null
       │
       └→ DB: notifications table
              │
              ▼ (sau đó, chạy mỗi 10 giây)
NotificationSenderJob (@Scheduled PT10S)
  │
  └→ NotificationSenderServiceImpl.sendDueNotifications()
       │
       │ 1. Lọc notification: sentAt IS NULL AND scheduledAt <= now
       │ 2. claimAttempt() để tránh gửi trùng
       │ 3. Gọi NotificationWsPublisher.publishToUser()
       │
       └→ template.convertAndSendToUser(
              userId,
              "/queue/notifications",
              NotificationPayload{...}
          )
              │
              ├→ Nếu user connected → markAsSent()
              └→ Nếu user offline → bỏ qua, retry sau (tối đa 3 lần)
```

**Client subscribe**: `STOMP.subscribe('/user/queue/notifications')`

---

## Kết nối WebSocket (phía client)

### Endpoint
```
ws://<host>/ws
```

### STOMP CONNECT headers
```
Authorization: Bearer <JWT_token>
```

### Auth flow (`WsAuthChannelInterceptor`)
1. Client gửi STOMP CONNECT với header `Authorization`
2. Interceptor decode JWT, lấy `sub` (UUID) → gán `Principal = userId.toString()`
3. Nếu JWT không hợp lệ → throw `MessagingException`, ngắt kết nối

### User destination mapping
Spring tự động mapping `/user/{userId}/queue/...` dựa trên `Principal` đã gán ở CONNECT.
Client chỉ cần subscribe `/user/queue/schedules/update` – Spring tự động route đúng.

---

## So sánh ScheduleWsPublisher vs NotificationWsPublisher

| Đặc điểm | ScheduleWsPublisher | NotificationWsPublisher |
|----------|-------------------|------------------------|
| Trigger | Event `ScheduleCreated` (tức thời) | Job `NotificationSenderJob` (10s/lần) |
| Payload | `ScheduleCreatedPayload` | `NotificationPayload` |
| Topic | `/user/queue/schedules/update` | `/user/queue/notifications` |
| Kiểm tra online | Không (luôn gửi) | Có (`userRegistry.getUser()`) |
| Retry | Không | Có (tối đa 3 lần, cách 30s) |
| Use case | UI cập nhật lịch real-time khi AI tạo | UI hiển thị toast reminder |
