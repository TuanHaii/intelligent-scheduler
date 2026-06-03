# Hướng dẫn Docker hóa dự án Intelligent Scheduler

## Mục lục

1. [Tổng quan](#1-tổng-quan)
2. [Công nghệ sử dụng](#2-công-nghệ-sử-dụng)
3. [Kiến trúc Docker](#3-kiến-trúc-docker)
4. [Bước 1: Tạo Dockerfile cho Backend](#4-bước-1-tạo-dockerfile-cho-backend)
5. [Bước 2: Cập nhật docker-compose](#5-bước-2-cập-nhật-composeyaml)
6. [Bước 3: Tạo file .env](#6-bước-3-tạo-file-env)
7. [Bước 4: Cấu hình application-docker.yml](#7-bước-4-cấu-hình-application-dockeryml)
8. [Bước 5: Tạo .dockerignore](#8-bước-5-tạo-dockerignore)
9. [Bước 6: Tích hợp Frontend React/Vite với Nginx](#9-bước-6-tích-hợp-frontend-reactvite-với-nginx)
10. [Bước 7: Build và chạy toàn bộ hệ thống](#10-bước-7-build-và-chạy-toàn-bộ-hệ-thống)
11. [Các lệnh thường dùng](#11-các-lệnh-thường-dùng)
12. [Xử lý sự cố thường gặp](#12-xử-lý-sự-cố-thường-gặp)

---

## 1. Tổng quan

Docker hóa giúp đóng gói toàn bộ ứng dụng cùng môi trường chạy vào một container, đảm bảo ứng dụng chạy giống nhau trên mọi máy (máy dev, máy CI/CD, server production).

Với dự án này, ta cần container hóa:

- **Frontend**: React/Vite (chạy trên Nginx)
- **Backend**: Spring Boot (Java 21) + WebSocket
- **Database**: PostgreSQL 15
- **Cache / Session store**: Redis 7
- **GUI tool**: pgAdmin

---

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ | Port |
|---|---|---|---|
| Frontend | React/Vite + TypeScript | 80 (Nginx) |
| Backend | Spring Boot 3.4.5 + Java 21 | 8080 |
| Database | PostgreSQL 15 | 5432 |
| Cache & Session | Redis 7 | 6379 |
| WebSocket | STOMP over WebSocket | (proxy qua Nginx) |
| AI | Google Gemini (LangChain4j) | (API calls) |
| Auth | JWT (OAuth2 Resource Server) | (trong app) |
| Reverse Proxy | Nginx (Alpine) | 80 → frontend, /api → backend, /ws → backend |

---

## 3. Kiến trúc Docker

Sau khi Docker hóa, hệ thống gồm 5 container chạy cùng network:

```
┌──────────────────────────────────────────────────────────────────┐
│                        Docker Network                             │
│                                                                   │
│  ┌──────────┐    ┌──────────┐    ┌──────────────────────────┐    │
│  │ Postgres  │    │  Redis   │    │    Spring Boot App       │    │
│  │ :5432     │    │ :6379    │    │    :8080 (internal)      │    │
│  └──────────┘    └──────────┘    └──────────┬───────────────┘    │
│                                            │                     │
│  ┌──────────┐    ┌──────────────────────────┘                     │
│  │ pgAdmin  │    │                         Proxy /api/*, /ws     │
│  │ :5050    │    ↓                                               │
│  │          │  ┌──────────────────────────┐                       │
│  └──────────┘  │   Nginx (Frontend)       │                       │
│                │   :80 ←── NGƯỜI DÙNG     │                       │
│                │   Serve React static      │                       │
│                │   + Reverse Proxy API/WS  │                       │
│                └──────────────────────────┘                       │
└──────────────────────────────────────────────────────────────────┘
```

**Luồng hoạt động:**
1. **Người dùng** vào trình duyệt, gọi `http://localhost:80`
2. **Nginx** serve file static của React (HTML, JS, CSS)
3. Khi React gọi API (`/api/v1/...`), **Nginx reverse proxy** → `app:8080`
4. Khi React kết nối WebSocket (`/ws`), **Nginx proxy** (có upgrade header) → `app:8080`
5. Spring Boot đọc/ghi dữ liệu vào PostgreSQL (`postgres:5432`)
6. Spring Boot dùng Redis để lưu session (`redis:6379`)
7. Spring Boot gọi Google Gemini API (ra ngoài internet)
8. pgAdmin cho phép dev quản lý PostgreSQL qua giao diện web

**Tại sao cần Nginx ở giữa?**
- **CORS**: Vì frontend và backend chỉ có 1 domain/port duy nhất (localhost:80), không bị lỗi CORS
- **WebSocket**: Nginx có cơ chế `Upgrade` header để forward WebSocket đúng cách
- **Tách biệt**: Frontend và backend có thể scale, deploy, cache riêng
- **Bảo mật**: Chỉ expose port 80 ra ngoài, backend hoàn toàn ẩn sau internal network

**Tại sao dùng Docker Compose?**
- Khởi tạo tất cả service chỉ với 1 lệnh
- Các container tự động kết nối qua network nội bộ
- Dễ dàng cấu hình biến môi trường, volume, restart policy
- Dễ dàng mở rộng (scale) sau này

---

## 4. Bước 1: Tạo Dockerfile cho Backend

Tạo file `Dockerfile` ở thư mục **gốc của dự án** (cùng cấp với `pom.xml`).

### Dockerfile là gì?
Là file cấu hình để Docker build thành image — giống như "công thức" đóng gói ứng dụng.

### Chiến lược: Multi-stage build

Dùng **2 giai đoạn** để tối ưu kích thước image:

| Giai đoạn | Tên | Mục đích | Base image |
|---|---|---|---|
| 1 | `build` | Compile code, đóng JAR | `maven:3.9-eclipse-temurin-21-alpine` |
| 2 | (final) | Chạy JAR | `eclipse-temurin:21-jre-alpine` |

**Tại sao cần multi-stage?**
- Image build cần Maven + JDK (~500MB) nhưng runtime chỉ cần JRE (~100MB)
- Multi-stage cho phép copy file từ stage build sang stage final, bỏ đi toàn bộ công cụ build
- Kết quả: image cuối cùng **nhẹ hơn ~5 lần**, giảm thời gian pull/push/deploy, giảm bề mặt tấn công bảo mật

### Nội dung Dockerfile

```dockerfile
# ==================== GIAI ĐOẠN 1: BUILD ====================
FROM maven:3.9-eclipse-temurin-21-alpine AS build

# Đặt thư mục làm việc trong container
WORKDIR /app

# Copy file pom.xml trước (để cache dependencies)
COPY pom.xml ./
COPY .mvn .mvn

# Download dependencies (layer riêng, tận dụng Docker cache)
# Chỉ chạy "dependency:go-offline" để lấy tất cả thư viện về local .m2
# Nếu pom.xml không đổi, layer này được cache, không cần chạy lại
RUN mvn dependency:go-offline -B

# Copy toàn bộ source code
COPY src ./src

# Build ứng dụng (bỏ qua test để tăng tốc)
RUN mvn package -DskipTests -B

# ==================== GIAI ĐOẠN 2: RUNTIME ====================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Tạo user không có quyền root để chạy app (bảo mật)
# Spring Boot khởi tạo user "spring" trong image chính thức
# Layer này nên để sẵn — ta tạo một user đơn giản
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Đặt thư mục làm việc
WORKDIR /app

# Copy JAR từ stage build sang stage runtime
COPY --from=build /app/target/*.jar app.jar

# Chuyển quyền sở hữu cho user không root
RUN chown -R appuser:appgroup /app

# Chuyển sang user không root
USER appuser

# Expose port 8080 (chỉ là documentation, không thực sự mở port)
EXPOSE 8080

# Entry point: chạy Spring Boot với profile "docker"
# Sử dụng exec form (JSON array) thay vì shell form để nhận signal đúng cách
ENTRYPOINT ["java", \
    "-jar", "app.jar", \
    "--spring.profiles.active=docker"]
```

### Giải thích chi tiết

#### `WORKDIR /app`
- Đặt thư mục hiện tại trong container là `/app`
- Mọi lệnh `COPY`, `RUN`, `ENTRYPOINT` sau đó đều dùng đường dẫn tương đối từ `/app`

#### `COPY pom.xml ./. && COPY .mvn .mvn`
- Copy riêng pom.xml trước khi copy source code
- Docker build từng layer; nếu layer `COPY src ./src` thay đổi thì Maven phải chạy lại từ đầu
- Tách pom.xml ra layer riêng: nếu chỉ sửa code (không sửa pom.xml), Docker lấy cache layer này, bỏ qua `mvn dependency:go-offline`

#### `RUN mvn dependency:go-offline -B`
- `dependency:go-offline`: tải toàn bộ dependencies về thư mục `.m2/repository`
- `-B` (batch mode): không tương tác, dùng cho CI/CD
- Mục đích: lưu dependencies vào Docker layer cache

#### `RUN mvn package -DskipTests -B`
- Compile code, chạy test (nếu có), đóng gói thành JAR
- `-DskipTests`: bỏ qua test khi build Docker (test nên chạy riêng ở CI pipeline)
- File JAR output: `target/intelligent-scheduler-0.0.1-SNAPSHOT.jar`

#### `FROM eclipse-temurin:21-jre-alpine`
- Image runtime chỉ chứa JRE (Java Runtime Environment), không có JDK, Maven, compiler
- `alpine`: bản rút gọn dùng Alpine Linux, chỉ ~5MB base image
- Tổng image cuối ~150-180MB (so với ~500MB nếu dùng JDK)

#### `USER appuser`
- Container mặc định chạy với user `root`
- Nếu attacker chiếm được container, có toàn quyền host
- Tạo user `appuser` với quyền tối thiểu — chỉ đọc/ghi trong `/app`
- Nguyên tắc **least privilege** trong bảo mật

#### `ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=docker"]`
- **exec form** (JSON array): gọi thẳng Java process, không qua shell — nhận được signal `SIGTERM` đúng cách
- **shell form** (`java -jar app.jar`): chạy qua `/bin/sh -c`, không forward signal, khi `docker stop` phải đợi timeout hoặc gửi `SIGKILL`
- `--spring.profiles.active=docker`: kích hoạt profile `docker` của Spring Boot

---

## 5. Bước 2: Cập nhật compose.yaml

### Tại sao cần sửa compose.yaml?
File `compose.yaml` hiện tại chỉ có Postgres, Redis, pgAdmin. Ta cần thêm service **app** (Spring Boot) và cấu hình mạng nội bộ để các container gọi nhau qua tên service thay vì localhost.

### Cấu trúc compose.yaml mới

```yaml
# compose.yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    container_name: scheduler-postgres
    environment:
      POSTGRES_USER: ${DB_USERNAME}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
      POSTGRES_DB: ${DB_NAME}
      TZ: UTC
    ports:
      - "${DB_PORT:-5432}:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    restart: unless-stopped
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USERNAME} -d ${DB_NAME}"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - scheduler-network

  redis:
    image: redis:7-alpine
    container_name: scheduler-redis
    ports:
      - "${REDIS_PORT:-6379}:6379"
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - scheduler-network

  pgadmin:
    image: dpage/pgadmin4
    container_name: scheduler-pgadmin
    environment:
      PGADMIN_DEFAULT_EMAIL: ${PGADMIN_EMAIL}
      PGADMIN_DEFAULT_PASSWORD: ${PGADMIN_PASSWORD}
    ports:
      - "${PGADMIN_PORT:-5050}:80"
    depends_on:
      postgres:
        condition: service_healthy
    restart: unless-stopped
    networks:
      - scheduler-network

  # ===== SERVICE MỚI: Spring Boot App =====
  app:
    build:
      context: .
      dockerfile: Dockerfile
    image: intelligent-scheduler:latest
    container_name: scheduler-app
    ports:
      - "${APP_PORT:-8080}:8080"
    environment:
      # === Database ===
      - DB_HOST=postgres           # Tên service trong compose — Docker DNS tự resolve
      - DB_PORT=5432               # Port internal của Postgres container
      - DB_NAME=${DB_NAME}
      - DB_USERNAME=${DB_USERNAME}
      - DB_PASSWORD=${DB_PASSWORD}

      # === Redis ===
      - REDIS_HOST=redis           # Tên service trong compose
      - REDIS_PORT=6379

      # === JWT ===
      - JWT_SECRET=${JWT_SECRET}

      # === Gemini AI ===
      - GEMINI_API_KEY=${GEMINI_API_KEY}
    depends_on:
      postgres:
        condition: service_healthy   # Chỉ start app khi Postgres sẵn sàng
      redis:
        condition: service_healthy   # Chỉ start app khi Redis sẵn sàng
    restart: unless-stopped
    networks:
      - scheduler-network

volumes:
  postgres_data:

networks:
  scheduler-network:
    driver: bridge
```

### Giải thích chi tiết

#### `container_name`
```yaml
container_name: scheduler-app
```
- Đặt tên cố định cho container, dễ nhận diện với `docker ps`
- Nếu không đặt, Docker tự sinh tên ngẫu nhiên (vd: `intelligent-scheduler_app_1`)

#### `healthcheck`
```yaml
healthcheck:
  test: ["CMD-SHELL", "pg_isready -U ${DB_USERNAME} -d ${DB_NAME}"]
  interval: 10s
  timeout: 5s
  retries: 5
```
- **Vấn đề**: Docker Compose không đợi container sẵn sàng, chỉ đợi container **started**
- Postgres có thể mất 5-10s để khởi tạo. App có thể kết nối trước khi Postgres sẵn sàng -> lỗi
- `healthcheck` là cơ chế Docker kiểm tra xem service đã thực sự sẵn sàng chưa
- `pg_isready`: lệnh kiểm tra Postgres đã accept connection chưa
- `condition: service_healthy`: App chỉ start khi Postgres báo healthy

#### `networks`
```yaml
networks:
  scheduler-network:
    driver: bridge
```
- Mặc định compose tạo network riêng cho mỗi file, tên tự động
- Đặt tên rõ ràng giúp kiểm soát và mở rộng sau này
- **bridge driver**: network ảo, các container trong cùng bridge có thể gọi nhau qua tên service
- App gọi Postgres qua `postgres:5432` (hostname = service name) thay vì `localhost:5432`

#### `build`
```yaml
build:
  context: .
  dockerfile: Dockerfile
image: intelligent-scheduler:latest
```
- `context: .`: Docker build context là thư mục hiện tại (gốc dự án)
- `dockerfile: Dockerfile`: tên file Dockerfile trong context
- `image: intelligent-scheduler:latest`: đặt tên cho image sau khi build

#### `environment` trong app service
```yaml
environment:
  - DB_HOST=postgres
  - DB_PORT=5432
```
- Các biến môi trường này Spring Boot đọc qua `${DB_HOST}`, `${DB_PORT}` trong `application.yml`
- Trong Docker network, `postgres` và `redis` resolve thành IP của container tương ứng

#### `depends_on` với `condition: service_healthy`
```yaml
depends_on:
  postgres:
    condition: service_healthy
  redis:
    condition: service_healthy
```
- `depends_on` cơ bản chỉ đảm bảo thứ tự start
- `condition: service_healthy` đảm bảo chỉ start app khi Postgres và Redis đã sẵn sàng thực sự
- Tránh lỗi `org.postgresql.util.PSQLException: Connection refused` ngay khi start

---

## 6. Bước 3: Tạo file .env

### Tại sao cần file .env?
- Không nên hardcode mật khẩu, API key, secret trong code (compose.yaml, application.yml)
- File `.env` được Docker Compose tự động đọc, inject vào compose.yaml dưới dạng `${TEN_BIEN}`
- `.env` được liệt kê trong `.gitignore` — không commit lên Git

### Nội dung file `.env`

Tạo file `.env` ở thư mục **gốc dự án**:

```env
# ============================================
# INTELLIGENT SCHEDULER — Docker Environment
# ============================================
# Copy file này thành .env và điền giá trị phù hợp
# KHÔNG bao giờ commit file này lên Git!

# --- PostgreSQL ---
DB_USERNAME=scheduler_admin
DB_PASSWORD=110505Hai@
DB_NAME=scheduler_db
DB_PORT=5432

# --- Redis ---
REDIS_PORT=6379

# --- pgAdmin ---
PGADMIN_EMAIL=admin@scheduler.com
PGADMIN_PASSWORD=admin
PGADMIN_PORT=5050

# --- JWT Secret ---
# Sinh bằng lệnh: openssl rand -base64 64
JWT_SECRET=8hrxmh/tJF8jDTayjmFC5BZ1m8IV4le3orEANr+T7F0nRNp65HOnIOPVY2aF0UQYQAsWvbGvDti029/b0waDgw==

# --- Gemini AI ---
# Lấy từ: https://aistudio.google.com/app/apikey
GEMINI_API_KEY=your-gemini-api-key-here

# --- App Port ---
APP_PORT=8080
```

### Giải thích

#### `#` — Comment
- Dòng bắt đầu bằng `#` là comment, bị bỏ qua khi đọc

#### Cú pháp `${TEN_BIEN:gia_tri_mac_dinh}`
- Trong compose.yaml, `${DB_PORT:-5432}` nghĩa là: lấy giá trị từ biến `DB_PORT`, nếu không có thì dùng `5432`
- Giúp file compose vẫn hoạt động ngay cả khi thiếu .env

#### `JWT_SECRET`
- Phải là chuỗi đủ dài (>= 256 bits cho HS256) để Spring Security chấp nhận
- Sinh bằng lệnh: `openssl rand -base64 64`
- Không dùng secret mặc định trong production

#### `.gitignore`
Đảm bảo file `.env` đã có trong `.gitignore`:

```gitignore
.env
```

---

## 7. Bước 4: Cấu hình application-docker.yml

### Tại sao cần profile "docker"?
- Khi chạy Docker, các service khác không ở `localhost` mà ở hostname khác (`postgres`, `redis`)
- Cần profile riêng để ghi đè cấu hình cho môi trường Docker
- Spring Boot tự động load `application-docker.yml` khi có `spring.profiles.active=docker`

### Nội dung

Tạo file `src/main/resources/application-docker.yml`:

```yaml
spring:
  datasource:
    # Trong Docker network, host = tên service, không phải localhost
    url: jdbc:postgresql://postgres:5432/${DB_NAME:scheduler_db}
    username: ${DB_USERNAME:scheduler_admin}
    password: ${DB_PASSWORD:110505Hai@}

  jpa:
    show-sql: false              # Tắt SQL log trong Docker (đỡ ồn)
    hibernate:
      ddl-auto: update

  data:
    redis:
      host: ${REDIS_HOST:redis}  # Redis host = tên service trong compose
      port: ${REDIS_PORT:6379}
```

### So sánh application-local.yml vs application-docker.yml

| Tham số | local (chạy tay) | docker |
|---|---|---|
| `DB_HOST` | `localhost` | `postgres` (tên service) |
| `REDIS_HOST` | `localhost` | `redis` (tên service) |
| `show-sql` | `true` | `false` (tránh log quá nhiều) |

---

## 8. Bước 5: Tạo .dockerignore

### Tại sao cần .dockerignore?
- Khi build Docker, toàn bộ context (thư mục dự án) được gửi tới Docker daemon
- File lớn không cần thiết (target/, .git/, .env) làm chậm build, tăng bộ nhớ
- `.dockerignore` liệt kê file/thư mục Docker bỏ qua, giống `.gitignore`

### Nội dung

Tạo file `.dockerignore` ở thư mục gốc:

```dockerignore
# === Maven build output ===
target/
*.jar
*.war

# === Git ===
.git/
.gitattributes
.gitignore

# === IDE ===
.idea/
.vscode/
*.iml
*.swp

# === OS ===
.DS_Store
Thumbs.db

# === Environment ===
.env
.env.*
*.local

# === Documentation (không cần trong image) ===
*.md
docs/
HELP.md
README.md

# === Docker ===
.dockerignore
Dockerfile
compose.yaml
```

### Giải thích

#### `target/`
- Thư mục chứa class files, JAR đã compile — chiếm nhiều MB
- Docker sẽ build lại từ source, không cần target cũ

#### `.env`
- Chứa secret, tuyệt đối không đưa vào image Docker
- Image có thể bị push lên registry, người khác pull về xem được

---

## 9. Bước 6: Tích hợp Frontend React/Vite với Nginx

### Tổng quan

Frontend React sẽ chạy trong container **Nginx** riêng. Nginx đóng 2 vai trò:

1. **Web server**: Serve file static của React (HTML, JS, CSS đã build)
2. **Reverse proxy**: Forward request API (`/api/*`) và WebSocket (`/ws`) về backend Spring Boot

Cấu trúc thư mục frontend đề xuất:

```
intelligent-scheduler/
├── frontend/                       # Toàn bộ code React ở đây
│   ├── Dockerfile                  # Dockerfile riêng cho frontend
│   ├── nginx.conf                  # Cấu hình Nginx
│   ├── package.json
│   ├── vite.config.ts
│   ├── public/
│   └── src/
├── ...                             # Backend code
```

---

### 9.1. Tạo Dockerfile cho Frontend

Tạo file `frontend/Dockerfile`:

```dockerfile
# ==================== GIAI ĐOẠN 1: BUILD REACT ====================
FROM node:22-alpine AS build

WORKDIR /app

# Copy package.json và lock file trước (cache dependencies)
COPY package.json package-lock.json ./

# Cài dependencies
RUN npm ci

# Copy source code
COPY . .

# Build React app (output: /app/dist/)
RUN npm run build

# ==================== GIAI ĐOẠN 2: NGINX SERVE ====================
FROM nginx:1.27-alpine AS runtime

# Copy file build React vào thư mục web root của Nginx
COPY --from=build /app/dist /usr/share/nginx/html

# Copy cấu hình Nginx tự viết
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Nginx expose port 80 mặc định
EXPOSE 80

# Nginx tự động start (CMD mặc định của image nginx)
```

**Giải thích:**

| Dòng | Ý nghĩa |
|---|---|
| `FROM node:22-alpine AS build` | Dùng Node 22 để build React (alpine = nhẹ) |
| `RUN npm ci` | Cài dependencies. `npm ci` nhanh hơn `npm install`, dùng lock file chính xác |
| `RUN npm run build` | Vite build React → output vào thư mục `dist/` |
| `FROM nginx:1.27-alpine` | Image Nginx siêu nhẹ (~25MB) |
| `COPY --from=build /app/dist /usr/share/nginx/html` | Copy file build từ stage 1 vào web root của Nginx |
| `COPY nginx.conf /etc/nginx/conf.d/default.conf` | Ghi đè config mặc định bằng config của mình |

---

### 9.2. Tạo cấu hình Nginx

Tạo file `frontend/nginx.conf`:

```nginx
server {
    listen 80;
    server_name localhost;

    # ===== GZIP: nén file tĩnh cho nhanh =====
    gzip on;
    gzip_types text/css application/javascript image/svg+xml;
    gzip_min_length 256;

    # ===== SERVE REACT STATIC =====
    root /usr/share/nginx/html;
    index index.html;

    # Với SPA (React Router), tất cả đường dẫn đều trả về index.html
    # để React tự xử lý routing ở client
    location / {
        try_files $uri $uri/ /index.html;
    }

    # ===== REVERSE PROXY: API =====
    location /api/ {
        # Proxy tới backend Spring Boot (tên service = "app", port = 8080)
        proxy_pass http://app:8080;

        # Forward header gốc của client
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    # ===== REVERSE PROXY: WEB SOCKET (STOMP) =====
    location /ws {
        proxy_pass http://app:8080;

        # WebSocket cần upgrade connection
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";

        # Forward header
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # Timeout cho WebSocket (kết nối dài)
        proxy_read_timeout 3600s;
        proxy_send_timeout 3600s;
    }
}
```

**Giải thích chi tiết:**

#### `location /`
```nginx
location / {
    try_files $uri $uri/ /index.html;
}
```
- React dùng client-side routing (`/schedules`, `/tasks`, ...) — không có file thật trên server
- `try_files $uri $uri/`: thử tìm file thật trước (CSS, JS, ảnh)
- Nếu không tìm thấy, trả về `index.html` để React tự route

#### `location /api/`
```nginx
proxy_pass http://app:8080;
```
- Mọi request tới `/api/v1/schedules`, `/api/v1/tasks`, ... được chuyển tiếp tới Spring Boot
- `app` là **tên service** trong compose.yaml — Docker DNS tự resolve thành IP container

#### `location /ws` — WebSocket
```nginx
proxy_http_version 1.1;
proxy_set_header Upgrade $http_upgrade;
proxy_set_header Connection "upgrade";
```
- **WebSocket** bắt đầu bằng HTTP request, sau đó **upgrade** lên WebSocket protocol
- `proxy_http_version 1.1`: WebSocket yêu cầu HTTP/1.1 (mặc định Nginx proxy dùng 1.0)
- `Upgrade` + `Connection "upgrade"`: báo hiệu cho backend chuyển sang WebSocket
- `proxy_read_timeout 3600s`: kết nối WebSocket có thể kéo dài hàng giờ, không dùng timeout mặc định 60s

---

### 9.3. Cập nhật compose.yaml — thêm service frontend

Thêm service `frontend` vào `compose.yaml`:

```yaml
services:
  # ... (postgres, redis, pgadmin, app giữ nguyên) ...

  # ===== SERVICE MỚI: Frontend React + Nginx =====
  frontend:
    build:
      context: ./frontend          # Thư mục chứa Dockerfile của frontend
      dockerfile: Dockerfile
    image: intelligent-scheduler-frontend:latest
    container_name: scheduler-frontend
    ports:
      - "${FRONTEND_PORT:-80}:80"  # Map port 80 host → 80 container
    depends_on:
      - app                        # Chỉ start khi app đã up
    restart: unless-stopped
    networks:
      - scheduler-network
```

**Vị trí đặt:** sau service `app` và trước `volumes`.

**Giải thích:**

| Tham số | Giá trị | Ý nghĩa |
|---|---|---|
| `build.context` | `./frontend` | Context build là thư mục `frontend/` (chứa code React) |
| `ports` | `"${FRONTEND_PORT:-80}:80"` | Map port 80 host (mặc định) vào port 80 container. Có thể đổi qua `.env` |
| `depends_on` | `app` | Nginx chỉ start khi backend đã sẵn sàng (nếu không, proxy 502) |
| `networks` | `scheduler-network` | Cùng network với app để gọi `http://app:8080` |

---

### 9.4. Cập nhật .env — thêm biến cho frontend

Thêm vào file `.env`:

```env
# --- Frontend ---
FRONTEND_PORT=80
```

---

### 9.5. Cập nhật .dockerignore cho frontend

Tạo file `frontend/.dockerignore`:

```dockerignore
node_modules/
dist/
.git
.env
.env.*
*.md
```

---

### 9.6. Cập nhật Vite config để dùng đúng API path

File `frontend/vite.config.ts` cần cấu hình proxy khi chạy dev (npm run dev) và base path:

```typescript
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Khi chạy dev (npm run dev) trên máy local, proxy API về backend
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,    // WebSocket support
      },
    },
  },
});
```

Khi deploy Docker, Nginx đã làm nhiệm vụ proxy này, nên Vite config chỉ dùng cho local dev.

### Tổng kết Bước 6

Sau bước này, cấu trúc thư mục có thêm:

```
frontend/
├── Dockerfile              # [MỚI] Build React + Nginx serve
├── nginx.conf              # [MỚI] Reverse proxy + static serve
├── .dockerignore           # [MỚI] Bỏ node_modules, dist
├── package.json
├── vite.config.ts
├── public/
└── src/
```

---

## 10. Bước 7: Build và chạy toàn bộ hệ thống

### Lệnh cơ bản

#### Build tất cả và chạy
```bash
docker compose up -d --build
```

Giải thích:
- `docker compose up`: tạo và start tất cả service (postgres, redis, pgadmin, app, frontend)
- `-d` (detach): chạy nền, không chiếm terminal
- `--build`: build lại image trước khi start (nếu có thay đổi code)

Sau lệnh này, mở trình duyệt vào `http://localhost:80` → thấy React app.

#### Build và chạy từng service

```bash
# Chỉ build backend
docker compose build app

# Chỉ build frontend
docker compose build frontend

# Restart từng service
docker compose up -d frontend
docker compose up -d app
```

#### Xem log
```bash
# Tất cả service
docker compose logs -f

# Chỉ frontend (Nginx log)
docker compose logs -f frontend

# Chỉ app (Spring Boot log)
docker compose logs -f app

# 50 dòng gần nhất
docker compose logs --tail=50 -f app
```

#### Dừng tất cả
```bash
docker compose down
```

#### Dừng và xóa volume (mất dữ liệu DB)
```bash
docker compose down -v
```

#### Chạy ở chế độ foreground (xem log realtime)
```bash
docker compose up --build
```

### Quy trình dev — build — chạy chuẩn

```bash
# 1. Sửa code backend xong, build lại image
docker compose build app

# 2. Restart app service
docker compose up -d app

# 3. Xem log backend
docker compose logs -f app

# --- Hoặc cho frontend ---

# 1. Sửa code frontend xong, build lại image
docker compose build frontend

# 2. Restart frontend
docker compose up -d frontend
```

---

## 11. Các lệnh thường dùng

```bash
# === QUẢN LÝ CONTAINER ===

# Xem trạng thái container
docker ps

# Xem tất cả container (kể cả đã dừng)
docker ps -a

# Vào shell container app
docker exec -it scheduler-app sh

# Vào shell PostgreSQL
docker exec -it scheduler-postgres psql -U scheduler_admin -d scheduler_db

# Xem log 1 container
docker logs scheduler-app -f --tail=100

# === QUẢN LÝ IMAGE ===

# Xem danh sách image
docker images

# Xóa image không dùng
docker image prune

# Xóa toàn bộ image, container, volume không dùng
docker system prune -a --volumes

# === QUẢN LÝ COMPOSE ===

# Xem trạng thái service
docker compose ps

# Restart 1 service
docker compose restart app

# Dừng 1 service
docker compose stop app

# Xóa container + network (giữ volume)
docker compose down

# Xóa tất cả (cả volume — mất DB data)
docker compose down -v
```

---

## 12. Xử lý sự cố thường gặp

### 12.1. App crash vì không kết nối được PostgreSQL

**Lỗi:**
```
org.postgresql.util.PSQLException: Connection to postgres:5432 refused
```

**Nguyên nhân:**
- Postgres chưa sẵn sàng khi app start
- Sai host/port trong environment

**Cách fix:**
1. Kiểm tra đã có `healthcheck` trong compose.yaml chưa
2. Kiểm tra log Postgres: `docker compose logs postgres`
3. Kiểm tra app dùng đúng profile: trong `entrypoint` phải có `--spring.profiles.active=docker`

### 12.2. Port bị conflict (đã có service chạy ngoài)

**Lỗi:**
```
Bind for 0.0.0.0:5432 failed: port is already allocated
```

**Nguyên nhân:**
- Máy bạn đã cài PostgreSQL/Redis native, chiếm port 5432/6379

**Cách fix:**
1. Dừng service native: `net stop postgresql-x64-15`
2. Hoặc đổi port publish trong `.env`:
   ```env
   DB_PORT=5433   # Map 5433 -> 5432 trong container
   REDIS_PORT=6380
   ```

### 12.3. Container exited ngay sau khi start

**Lỗi:**
```
docker ps -> scheduler-app Exited (1) ...
```

**Cách debug:**
```bash
# Xem log
docker compose logs app

# Vào container (nếu còn chạy)
docker exec -it scheduler-app sh

# Kiểm tra file JAR
ls -la /app/app.jar

# Kiểm tra Java version
java -version
```

### 12.4. Build chậm do không cache được dependencies

**Nguyên nhân:**
- Thay đổi `pom.xml` khiến layer `mvn dependency:go-offline` chạy lại

**Cách fix:**
- Docker cache hoạt động theo layer, thay đổi layer nào thì từ layer đó về sau đều rebuild
- Hạn chế thay đổi pom.xml không cần thiết

### 12.5. WebSocket không kết nối được

**Triệu chứng:**
- Client không connect được STOMP endpoint
- `WebSocket connection to 'ws://host/ws' failed`

**Nguyên nhân:**
- CORS configuration không cho phép origin từ client
- Client dùng sai endpoint

**Cách fix:**
Kiểm tra log app:
```bash
docker compose logs -f app | grep WS
```
Tìm log `[WS] STOMP CONNECT received` — nếu không có, client không tới được server.

---

## Tổng kết

Sau khi hoàn thành Docker hóa, cấu trúc thư mục dự án có thêm các file:

```
intelligent-scheduler/
├── Dockerfile                          # [MỚI] Build backend (multi-stage)
├── .dockerignore                       # [MỚI] Loại trừ file không cần
├── .env                                # [MỚI] Biến môi trường (KHÔNG commit)
├── compose.yaml                        # [SỬA] Thêm service app + frontend
├── frontend/
│   ├── Dockerfile                      # [MỚI] Build React + Nginx serve
│   ├── nginx.conf                      # [MỚI] Reverse proxy API/WS
│   ├── .dockerignore                   # [MỚI] Loại trừ node_modules, dist
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
└── src/main/resources/
    └── application-docker.yml          # [MỚI] Cấu hình cho Docker profile
```

**Luồng build tổng quát:**

```bash
# Lần đầu: build toàn bộ và chạy
docker compose up -d --build

# Sau khi sửa code backend
docker compose build app
docker compose up -d app

# Sau khi sửa code frontend
docker compose build frontend
docker compose up -d frontend
```

**Hệ thống sau khi chạy:**

| Container | URL | Mô tả |
|---|---|---|
| `scheduler-frontend` | `http://localhost:80` | React app (qua Nginx) |
| `scheduler-app` | (internal) | Spring Boot API |
| `scheduler-postgres` | (internal) | Database |
| `scheduler-redis` | (internal) | Cache/Session |
| `scheduler-pgadmin` | `http://localhost:5050` | GUI quản lý DB |

**Kích thước image cuối cùng:**
- Backend: ~150-180MB (Alpine + JRE 21 + JAR)
- Frontend: ~25-40MB (Nginx Alpine + static files)
- Postgres, Redis, pgAdmin: images official nhẹ
