# WebSocket Notification Real-time Push Fix

## Vấn đề

Kết nối WebSocket STOMP thành công, nhưng notification không được push real-time.
Chỉ khi reload frontend (gọi REST API `GET /api/v1/notifications`) mới thấy notification.

## Root Cause

### 1. `SimpMessagingTemplate.convertAndSendToUser()` không throw khi user offline

Spring WebSocket âm thầm drop message nếu user **không có active STOMP session** — không hề throw exception.
Hậu quả:

```
NotificationSenderJob (10s)
  └── findPendingToSend → tìm thấy notification
  └── claimAttempt     → retryCount=1, lastAttemptAt=now
  └── publishToUser    → convertAndSendToUser → DÙ USER OFFLINE VẪN "THÀNH CÔNG" (ko exception)
  └── markAsSent       → sentAt=now → notification mất vĩnh viễn khỏi queue push
  └── User reload page → REST API trả về notification (vì không filter sentAt)
```

### 2. `findPendingToSend` không filter `lastAttemptAt`

Query chỉ check `sentAt IS NULL` → mỗi 10s cùng notification bị claim lại, không có cơ chế backoff.

### 3. `findPendingRetry` overlap với `findPendingToSend`

Cho phép `lastAttemptAt IS NULL` → notification chưa từng attempt bị xử lý ở cả 2 nơi.

### 4. Không có heartbeat

WebSocket dễ bị đóng âm thầm (timeout) mà không ai biết.

## Các file đã sửa

| File | Thay đổi |
|------|----------|
| `infrastructure/websocket/NotificationWsPublisher.java` | Inject `SimpUserRegistry`, kiểm tra session trước khi push, trả về `boolean` |
| `application/notification/service/impl/NotificationSenderServiceImpl.java` | Chỉ `markAsSent` khi push thực sự thành công; thêm xử lý retry candidates |
| `infrastructure/jpa/SpringDataNotificationJpaRepository.java` | `findPendingToSend` thêm `lastAttemptAt IS NULL`; `findPendingRetry` thêm `lastAttemptAt IS NOT NULL` |
| `infrastructure/websocket/WebSocketConfig.java` | Thêm heartbeat 10s |

## Chi tiết các fix

### Fix 1: `NotificationWsPublisher.java` — Kiểm tra session

```java
// TRƯỚC:
public void publishToUser(String userId, NotificationPayload payload) {
    template.convertAndSendToUser(userId, "/queue/notifications", payload);
}

// SAU:
public boolean publishToUser(String userId, NotificationPayload payload) {
    var user = userRegistry.getUser(userId);
    if (user == null || !user.hasSessions()) {
        log.warn("[WS] User {} not connected, skip push", userId);
        return false;
    }
    template.convertAndSendToUser(userId, "/queue/notifications", payload);
    return true;
}
```

### Fix 2: `NotificationSenderServiceImpl.java` — Conditional markAsSent

```java
// TRƯỚC:
wsPublisher.publishToUser(n.getUserId().toString(), payload);
boolean marked = notificationRepository.markAsSent(n.getId(), ...); // luôn gọi

// SAU:
boolean pushed = wsPublisher.publishToUser(n.getUserId().toString(), payload);
if (pushed) {
    boolean marked = notificationRepository.markAsSent(n.getId(), ...);
} else {
    // Không markAsSent — sẽ retry sau
}
```

Thêm xử lý retry:
```java
// 1. Fresh notifications (chưa từng attempt)
List<Notification> pending = notificationRepository.findPendingToSend(now, 200);
processNotifications(pending, now);

// 2. Retry notifications (đã attempt nhưng chưa gửi được, retryCount < 3, lastAttempt > 30s)
OffsetDateTime retryAfter = now.minusSeconds(30);
List<Notification> retry = notificationRepository.findPendingRetry(retryAfter, 200);
processNotifications(retry, now);
```

### Fix 3: `SpringDataNotificationJpaRepository.java` — Query

**findPendingToSend** — chỉ lấy notification chưa từng attempt:
```sql
WHERE n.scheduledAt <= :now
  AND n.sentAt IS NULL
  AND n.lastAttemptAt IS NULL           -- ← thêm
```

**findPendingRetry** — chỉ lấy notification đã attempt và đủ thời gian chờ:
```sql
WHERE n.sentAt IS NULL
  AND n.retryCount < 3
  AND n.lastAttemptAt IS NOT NULL       -- ← đổi từ (IS NULL OR < :retryAfter)
  AND n.lastAttemptAt < :retryAfter
```

### Fix 4: `WebSocketConfig.java` — Heartbeat

```java
registry.enableSimpleBroker("/queue")
        .setHeartbeatValue(new long[]{10000, 10000});  // ← ping/pong mỗi 10s
```

## Kiểm tra Frontend

### Destination subscribe

Frontend phải subscribe vào `/user/queue/notifications` (có prefix `/user/`):

```javascript
// ✅ ĐÚNG:
stompClient.subscribe('/user/queue/notifications', (msg) => {
    const noti = JSON.parse(msg.body);
    // { id, type, content, scheduleId, scheduledAt }
});

// ❌ SAI — sẽ không nhận được push:
stompClient.subscribe('/queue/notifications', ...);
```

### JWT trong CONNECT header

```javascript
const client = new StompJs.Client({
    brokerURL: 'ws://localhost:8080/ws',
    connectHeaders: {
        Authorization: 'Bearer ' + jwtToken
    }
});
```

## Luồng hoạt động sau fix

```
ReminderEnqueueJob (1 phút)
  └── Tạo notification với scheduledAt = startTime - 15min

NotificationSenderJob (10 giây)
  ├── findPendingToSend → chỉ lấy lastAttemptAt IS NULL (fresh)
  ├── claimAttempt     → retryCount++, lastAttemptAt=now
  ├── publishToUser
  │     ├── user có session? → convertAndSendToUser → markAsSent ✅
  │     └── user offline?    → return false → KHÔNG markAsSent → sẽ retry
  │
  └── findPendingRetry → lấy notification có lastAttemptAt > 30s, retryCount < 3
        └── process như trên

Khi user connect lại → job chạy → tìm thấy notification pending → push thành công
```

## Luồng retry

```
Attempt 1: claimAttempt → push fail → lastAttemptAt=T, retryCount=1 (ko markAsSent)
Attempt 2: (T+30s) findPendingRetry → claimAttempt → push fail → retryCount=2
Attempt 3: (T+60s) findPendingRetry → claimAttempt → push fail → retryCount=3
Attempt 4: retryCount >= 3 → không còn trong findPendingRetry → abandon

Nếu push thành công ở bất kỳ attempt nào → markAsSent → thoát retry
```
