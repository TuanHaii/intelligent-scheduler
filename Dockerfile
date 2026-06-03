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

# Cài curl cho healthcheck
RUN apk add --no-cache curl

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