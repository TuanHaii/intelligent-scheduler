# History — WebSocket Notification Fix

## Vấn đề gốc
Notification không push real-time qua WebSocket STOMP. Chỉ hiện khi reload frontend (REST API).

## Root cause

### 1. `convertAndSendToUser()` không throw khi user offline
`SimpMessagingTemplate.convertAndSendToUser()` âm thầm drop message nếu user không có active STOMP session.
Hậu quả: `markAsSent()` vẫn được gọi dù chưa gửi được → notification mất vĩnh viễn.

### 2. `findPendingToSend` không filter `lastAttemptAt`
Query chỉ check `sentAt IS NULL` → notification bị claim lại mỗi 10s, không có backoff.

### 3. `findPendingRetry` overlap với `findPendingToSend`
Cho phép `lastAttemptAt IS NULL` → cùng notification xử lý ở cả fresh lẫn retry.

### 4. `retryCount < 3` khiến notification bị abandon sớm
Nếu user offline trong vòng 90s (3 lần retry × 30s), notification bị bỏ rơi vĩnh viễn dù `sent_at = NULL`.
Thực tế: notification `id=12` có `retry_count=3, sent_at=NULL, last_attempt_at=14:22:23`.

---

## Các file đã sửa

### `infrastructure/websocket/NotificationWsPublisher.java`
- **Before**: `publishToUser()` là `void`, gọi `convertAndSendToUser()` mù quáng
- **After**: Inject `SimpUserRegistry`, kiểm tra user có active session không → trả về `boolean`
- Nếu user offline → `return false`, không push → `NotificationSenderServiceImpl` không gọi `markAsSent`

### `application/notification/service/impl/NotificationSenderServiceImpl.java`
- **Before**: Gọi `markAsSent()` bất kể push thành công hay không
- **After**: Chỉ gọi `markAsSent()` khi `publishToUser()` trả về `true`
- Thêm `processNotifications()` tái sử dụng cho cả fresh và retry
- `sendDueNotifications()` xử lý 2 bước:
  1. Fresh: `findPendingToSend()` — chưa từng attempt
  2. Retry: `findPendingRetry()` — đã attempt, retryCount < 3, lastAttempt > 30s

### `infrastructure/jpa/SpringDataNotificationJpaRepository.java`
- `findPendingToSend`: thêm `AND n.lastAttemptAt IS NULL` — chỉ lấy fresh
- `findPendingRetry`: đổi `(IS NULL OR < :retryAfter)` → `IS NOT NULL AND < :retryAfter` — không overlap
- `findPendingRetry`: **xóa `AND n.retryCount < 3`** — retry vô hạn, không abandon notification nữa

### `infrastructure/websocket/WebSocketConfig.java`
- Thêm heartbeat `setHeartbeatValue(new long[]{10000, 10000})` → **reverted** vì gây lỗi startup

---

## Luồng hoạt động sau fix

```
Tạo notification (ReminderEnqueueJob / API)
    │
NotificationSenderJob (10s)
    ├── findPendingToSend (lastAttemptAt IS NULL)
    ├── claimAttempt → retryCount++, lastAttemptAt=now
    ├── publishToUser
    │     ├── user có session? → convertAndSendToUser → markAsSent ✅
    │     └── user offline?    → return false → KHÔNG markAsSent
    │
     └── findPendingRetry (lastAttemptAt > 30s, không giới hạn retry)
          └── process như trên
```

## Lưu ý kiểm tra

1. **Xác nhận notification tồn tại trong DB** với `sent_at IS NULL` và `last_attempt_at IS NULL`:
   ```sql
   SELECT * FROM notifications WHERE sent_at IS NULL AND last_attempt_at IS NULL;
   ```

2. **Frontend subscribe đúng destination**: `/user/queue/notifications` (có `/user/` prefix)

3. **Gửi JWT trong CONNECT header**:
   ```javascript
   connectHeaders: { Authorization: 'Bearer ' + jwtToken }
   ```

4. **Log kiểm tra**:
   - `[REMINDER]` — ReminderEnqueueJob tạo notification
   - `[WS]` — WebSocket push
   - `[NOTI]` — NotificationSenderServiceImpl xử lý
