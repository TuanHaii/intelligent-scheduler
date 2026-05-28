# Intelligent Scheduling Assistant System — API Documentation for Frontend

Tài liệu này dành cho FE để tích hợp API đúng format với backend hiện tại.

---

## 1) Tổng quan

- **Base URL**: `/api/v1`
- **Format**: JSON
- **Auth**: `JWT Bearer Token`
- **CORS allowed origins**:
  - `http://localhost:3000`
  - `http://localhost:5173`

### Header chuẩn cho API cần đăng nhập
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

### Quy ước response
Hiện tại backend đang dùng **nhiều kiểu response khác nhau**:

1. **`ApiResponse<T>`**
   ```json
   {
     "status": 200,
     "message": "Success",
     "data": {}
   }
   ```

2. **DTO trả trực tiếp**
   ```json
   {
     "id": 1,
     "title": "..."
   }
   ```

3. **Plain string**
   ```text
   Xóa lịch thành công!
   ```

4. **ErrorResponse**
   ```json
   {
     "status": 400,
     "error": "Bad Request",
     "message": "...",
     "timestamp": "2026-05-27T10:00:00+07:00"
   }
   ```

---

## 2) Authentication APIs

### 2.1 Register
**POST** `/api/v1/auth/register`

#### Request body
```json
{
  "email": "user@example.com",
  "password": "123456",
  "fullName": "Nguyen Van A"
}
```

#### DTO: `RegisterRequest`
- `email`: required, valid email
- `password`: required, minimum 6 ký tự
- `fullName`: optional

#### Success response
- **201 Created**
```text
Đăng ký tài khoản thành công! Hệ thống đang gửi email chào mừng.
```

#### Validation rules
- `email` không được rỗng, phải đúng định dạng email
- `password` không được rỗng, tối thiểu 6 ký tự

---

### 2.2 Login
**POST** `/api/v1/auth/login`

#### Request body
```json
{
  "email": "user@example.com",
  "password": "123456"
}
```

#### DTO: `LoginRequest`
- `email`: required
- `password`: required

#### Success response
**200 OK**
```json
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

#### DTO: `TokenResponse`
- `accessToken`: JWT access token
- `refreshToken`: refresh token
- `tokenType`: thường là `Bearer`
- `expiresIn`: thời gian hết hạn theo giây

#### FE lưu ý
- Dùng `accessToken` để gắn vào header `Authorization`
- `refreshToken` nên lưu an toàn theo flow hiện tại của dự án

---

## 3) User APIs

### 3.1 Get current user profile
**GET** `/api/v1/users/me`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```json
{
  "id": "7f9f2e0a-1111-2222-3333-444444444444",
  "email": "user@example.com",
  "fullName": "Nguyen Van A",
  "role": "USER",
  "workingHourStart": "08:00:00",
  "workingHourEnd": "17:00:00",
  "timezone": "Asia/Ho_Chi_Minh",
  "isEmailVerified": true
}
```

#### DTO: `UserProfileResponse`
- `id`: UUID
- `email`
- `fullName`
- `role`
- `workingHourStart`: `LocalTime`
- `workingHourEnd`: `LocalTime`
- `timezone`
- `isEmailVerified`

---

### 3.2 Update working preferences
**PUT** `/api/v1/users/me/preferences`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "workingHourStart": "08:00:00",
  "workingHourEnd": "17:30:00",
  "timezone": "Asia/Ho_Chi_Minh"
}
```

#### DTO: `UpdatePreferencesRequest`
- `workingHourStart`: format `HH:mm:ss`
- `workingHourEnd`: format `HH:mm:ss`
- `timezone`: format kiểu `Asia/Ho_Chi_Minh`

#### Success response
**200 OK**
```text
Cập nhật cấu hình thành công!
```

#### FE lưu ý
- FE phải gửi đúng format giờ `HH:mm:ss`
- Backend hiện sẽ trả lỗi parse nếu format sai

---

## 4) Task APIs

### 4.1 Create task
**POST** `/api/v1/tasks`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "title": "Prepare weekly report",
  "description": "Summarize KPI and progress",
  "priority": "HIGH",
  "estimatedDurationMinutes": 60,
  "deadline": "2026-05-27T18:00:00+07:00"
}
```

#### DTO: `TaskRequest`
- `title`: required
- `description`: optional
- `priority`: required
- `estimatedDurationMinutes`: required, tối thiểu 5
- `deadline`: optional (`OffsetDateTime`)

#### Success response
**201 Created**
```json
{
  "id": 123,
  "title": "Prepare weekly report",
  "description": "Summarize KPI and progress",
  "priority": "HIGH",
  "status": "TODO",
  "estimatedDuration": 60,
  "createdAt": "2026-05-26T15:00:00+07:00",
  "deadline": "2026-05-27T18:00:00+07:00"
}
```

#### DTO: `TaskResponse`
- `id`
- `title`
- `description`
- `priority`
- `status`
- `estimatedDuration`
- `createdAt`
- `deadline`

---

### 4.2 Get tasks
**GET** `/api/v1/tasks`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Query params
- `status` *(optional)*
  - `TODO`
  - `IN_PROGRESS`
  - `DONE`

#### Example
```http
GET /api/v1/tasks?status=TODO
```

#### Success response
**200 OK**
```json
[
  {
    "id": 123,
    "title": "Prepare weekly report",
    "description": "Summarize KPI and progress",
    "priority": "HIGH",
    "status": "TODO",
    "estimatedDuration": 60,
    "createdAt": "2026-05-26T15:00:00+07:00",
    "deadline": "2026-05-27T18:00:00+07:00"
  }
]
```

---

### 4.3 Update task
**PUT** `/api/v1/tasks/{taskId}`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
Dùng cùng schema như `TaskRequest`.

#### Example
```json
{
  "title": "Prepare weekly report v2",
  "description": "Updated description",
  "priority": "MEDIUM",
  "estimatedDurationMinutes": 90,
  "deadline": "2026-05-28T10:00:00+07:00"
}
```

#### Success response
**200 OK**
```json
{
  "id": 123,
  "title": "Prepare weekly report v2",
  "description": "Updated description",
  "priority": "MEDIUM",
  "status": "TODO",
  "estimatedDuration": 90,
  "createdAt": "2026-05-26T15:00:00+07:00",
  "deadline": "2026-05-28T10:00:00+07:00"
}
```

---

### 4.4 Update task status
**PATCH** `/api/v1/tasks/{id}/status`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Query params
- `status`: required
  - `TODO`
  - `IN_PROGRESS`
  - `DONE`

#### Example
```http
PATCH /api/v1/tasks/123/status?status=IN_PROGRESS
```

#### Success response
**200 OK**
```text
Cập nhật trạng thái Task thành công!
```

---

### 4.5 Delete task
**DELETE** `/api/v1/tasks/{id}`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```text
Xóa Task thành công!
```

---

## 5) Schedule APIs

### 5.1 Create schedule
**POST** `/api/v1/schedules`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "taskId": 123,
  "title": "Team meeting",
  "startTime": "2026-05-27T09:00:00+07:00",
  "endTime": "2026-05-27T10:00:00+07:00",
  "type": "TIME_BLOCK"
}
```

#### DTO: `ScheduleRequest`
- `taskId`: optional, có thể null nếu schedule tự do
- `title`: required
- `startTime`: required, `OffsetDateTime`
- `endTime`: required, `OffsetDateTime`
- `type`: optional, backend có thể tự xác định

#### Success response
**201 Created**
```json
{
  "id": 1,
  "taskId": 123,
  "taskTitle": "Prepare weekly report",
  "startTime": "2026-05-27T09:00:00+07:00",
  "endTime": "2026-05-27T10:00:00+07:00",
  "status": "SCHEDULED",
  "type": "TIME_BLOCK"
}
```

#### DTO: `ScheduleResponse`
- `id`
- `taskId`
- `taskTitle`
- `startTime`
- `endTime`
- `status`
- `type`

---

### 5.2 Get schedules by range
**GET** `/api/v1/schedules?start=...&end=...`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Query params
- `start`: required, ISO-8601 `OffsetDateTime`
- `end`: required, ISO-8601 `OffsetDateTime`

#### Example
```http
GET /api/v1/schedules?start=2026-05-27T00:00:00+07:00&end=2026-05-27T23:59:59+07:00
```

#### Success response
**200 OK**
```json
[
  {
    "id": 1,
    "taskId": 123,
    "taskTitle": "Prepare weekly report",
    "startTime": "2026-05-27T09:00:00+07:00",
    "endTime": "2026-05-27T10:00:00+07:00",
    "status": "SCHEDULED",
    "type": "TIME_BLOCK"
  }
]
```

#### FE lưu ý
- Nếu dấu `+` trong timezone bị encode thành khoảng trắng, backend có logic sửa lại
- FE vẫn nên gửi đúng chuẩn ISO-8601

---

### 5.3 Get schedule by id
**GET** `/api/v1/schedules/{id}`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```json
{
  "id": 1,
  "taskId": 123,
  "taskTitle": "Prepare weekly report",
  "startTime": "2026-05-27T09:00:00+07:00",
  "endTime": "2026-05-27T10:00:00+07:00",
  "status": "SCHEDULED",
  "type": "TIME_BLOCK"
}
```

---

### 5.4 Update schedule
**PATCH** `/api/v1/schedules/{id}`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "taskId": 123,
  "title": "Updated meeting title",
  "startTime": "2026-05-27T10:00:00+07:00",
  "endTime": "2026-05-27T11:00:00+07:00",
  "status": "SCHEDULED"
}
```

#### DTO: `ScheduleUpdateRequest`
- `taskId`: optional
- `title`: optional
- `startTime`: required
- `endTime`: required
- `status`: optional

#### Success response
**200 OK**
```json
{
  "id": 1,
  "taskId": 123,
  "taskTitle": "Updated meeting title",
  "startTime": "2026-05-27T10:00:00+07:00",
  "endTime": "2026-05-27T11:00:00+07:00",
  "status": "SCHEDULED",
  "type": "TIME_BLOCK"
}
```

---

### 5.5 Delete schedule
**DELETE** `/api/v1/schedules/{id}`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```text
Xóa lịch thành công!
```

---

### 5.6 Get free slots
**GET** `/api/v1/schedules/free-slots`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Query params
- `date`: required, format `YYYY-MM-DD`
- `durationMinutes`: required, integer >= 1

#### Example
```http
GET /api/v1/schedules/free-slots?date=2026-05-27&durationMinutes=60
```

#### Success response
**200 OK**
```json
[
  {
    "startTime": "2026-05-27T08:00:00+07:00",
    "endTime": "2026-05-27T09:00:00+07:00"
  },
  {
    "startTime": "2026-05-27T14:00:00+07:00",
    "endTime": "2026-05-27T15:00:00+07:00"
  }
]
```

#### FE lưu ý
- Đây là endpoint mà AI tool bên trong hệ thống cũng đang gọi để kiểm tra lịch trống
- FE có thể dùng endpoint này để preview trước khi tạo schedule

---

## 6) Conversation APIs

### 6.1 Create conversation
**POST** `/api/v1/conversations`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "title": "Planning tuần này"
}
```

#### DTO: `CreateConversationRequest`
- `title`: optional

#### Success response
**200 OK**
```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "id": 10,
    "title": "Planning tuần này"
  }
}
```

#### Notes
- Nếu không gửi body, backend vẫn tạo conversation với `title = null`
- Dù create mới, hiện controller đang trả `200 OK`

---

### 6.2 Get list conversations
**GET** `/api/v1/conversations`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```json
{
  "status": 200,
  "message": "Success",
  "data": [
    {
      "id": 10,
      "title": "Planning tuần này"
    }
  ]
}
```

---

### 6.3 Get conversation detail
**GET** `/api/v1/conversations/{id}`

#### Headers
```http
Authorization: Bearer <access_token>
```

#### Success response
**200 OK**
```json
{
  "id": 10,
  "title": "Planning tuần này",
  "messages": [
    {
      "id": 3763,
      "role": "USER",
      "content": "ngày 2/6 tôi có lịch bận không?",
      "createdAt": "2026-05-26T15:04:27+07:00"
    },
    {
      "id": 3764,
      "role": "AI",
      "content": "Bạn đang trống vào...",
      "createdAt": "2026-05-26T15:04:28+07:00"
    }
  ]
}
```

#### DTO: `ConversationDetailResponse`
- `id`
- `title`
- `messages[]`

#### DTO: `MessageResponse`
- `id`
- `role`
- `content`
- `createdAt`

---

## 7) Chat API

### 7.1 Chat with AI
**POST** `/api/v1/chat/{conversationId}`

#### Headers
```http
Authorization: Bearer <access_token>
Content-Type: application/json
```

#### Request body
```json
{
  "message": "Ngày 2/6 tôi có lịch bận không?"
}
```

#### DTO: `ChatRequest`
- `message`: required
- `conversationId`: có trong DTO, nhưng hiện controller đang lấy `conversationId` từ path param. FE **không cần** gửi field này nếu backend không dùng.

#### Success response
**200 OK**
```json
{
  "status": 200,
  "message": "Success",
  "data": {
    "response": "Bạn đang trống từ 09:00 đến 11:00...",
    "conversationId": 10
  }
}
```

#### DTO: `ChatResponse`
- `response`
- `conversationId`

#### FE lưu ý quan trọng
- FE chỉ cần gửi `message`
- `conversationId` nằm ở URL path
- Đây là endpoint chat AI, có thể mất thêm thời gian nếu backend phải gọi tool kiểm tra free slots

---

## 8) Common Response Models

### 8.1 `ApiResponse<T>`
Dùng ở một số endpoint của `ConversationController`.

```json
{
  "status": 200,
  "message": "Success",
  "data": {}
}
```

### 8.2 `ErrorResponse`
Dùng bởi global exception handler.

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Đã xảy ra lỗi",
  "timestamp": "2026-05-27T10:00:00+07:00"
}
```

#### Các kiểu lỗi đang có
- **400 Bad Request**: validation fail, JSON sai format, nghiệp vụ sai
- **500 Internal Server Error**: lỗi hệ thống chưa bắt được

---

## 9) DTO / Format lưu ý cho FE

### 9.1 Date-time format
- `OffsetDateTime`:
  ```text
  2026-05-27T09:00:00+07:00
  ```
- `LocalDate`:
  ```text
  2026-05-27
  ```
- `LocalTime`:
  ```text
  08:00:00
  ```

### 9.2 Enum values
FE cần gửi đúng enum string theo backend.

- `TaskStatus`: `TODO`, `IN_PROGRESS`, `DONE`
- `Priority`: theo enum backend hiện tại
- `ScheduleStatus`: theo enum backend hiện tại
- `ScheduleType`: theo enum backend hiện tại

### 9.3 Auth subject
Backend đang lấy `userId` từ JWT subject (`sub`).
FE chỉ cần gửi access token đúng, không cần truyền userId vào body.

---

## 10) FE integration checklist

- [ ] Login để lấy `accessToken`
- [ ] Gắn `Authorization: Bearer <accessToken>` cho mọi request cần auth
- [ ] Dùng format thời gian đúng chuẩn ISO-8601 / HH:mm:ss / YYYY-MM-DD tùy endpoint
- [ ] Handle nhiều kiểu response: JSON object, JSON array, plain string
- [ ] Với chat: tạo conversation trước nếu muốn lưu lịch sử chat rõ ràng
- [ ] Với free-slots: gọi `/schedules/free-slots` nếu muốn preview trước khi chat hoặc tạo schedule

---

## 11) Gợi ý flow thực tế cho FE

### Flow tạo cuộc trò chuyện + chat
1. Gọi `POST /api/v1/conversations`
2. Lấy `conversationId`
3. Gọi `POST /api/v1/chat/{conversationId}` với body:
   ```json
   { "message": "Ngày mai tôi có lịch bận không?" }
   ```
4. Gọi `GET /api/v1/conversations/{id}` để load lại history nếu cần

### Flow kiểm tra lịch trống
1. Gọi `GET /api/v1/schedules/free-slots?date=YYYY-MM-DD&durationMinutes=60`
2. Render danh sách slot cho người dùng chọn
3. Nếu cần, gọi `POST /api/v1/schedules` để tạo lịch

---

## 12) Notes cho FE khi debug

Nếu request trả lỗi, backend hiện có thể trả:
- validation errors ở dạng map string trong `message`
- JSON parse error nếu sai format thời gian
- `500` nếu có lỗi hệ thống

Nếu cần chuẩn hóa thêm sang một response contract thống nhất, backend có thể refactor ở bước sau.

