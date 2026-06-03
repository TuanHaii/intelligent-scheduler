package com.example.intelligent_scheduler.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    // Cấu hình bảo mật sẽ được thực hiện ở đây
    // Ví dụ: cấu hình JWT, OAuth2, hoặc các phương thức xác thực khác
    // cung cấp các bean liên quan đến bảo mật như AuthenticationManager, PasswordEncoder, v.v.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // tắt CSRF
                .csrf(AbstractHttpConfigurer::disable)
                // Tạm thời tắt CORS để dễ test từ Postman (sau này có Frontend sẽ bật lại)
                //.cors(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                //  phân quyền các enpoint
                .authorizeHttpRequests(auth -> auth
                        // Cho phép tất cả mọi người truy cập vào các API đăng ký, đăng nhập
                        .requestMatchers("/api/v1/auth/**").permitAll() // Cho phép truy cập không cần xác thực vào các endpoint liên quan đến auth
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .anyRequest().authenticated() // Yêu cầu xác thực cho tất cả các endpoint khác
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults()) // Sử dụng JWT để xác thực
                );
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 1. Cho phép Frontend ở cổng 3000 (và 5173 dự phòng) gọi sang
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",
                "http://localhost:5173"
        ));

        // 2. Cho phép các Method HTTP
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // 3. Cho phép Frontend gửi kèm Header (đặc biệt là header Authorization chứa Token)
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));

        // 4. Cho phép gửi Cookie/Credential nếu cần
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Áp dụng luật này cho TẤT CẢ các đường dẫn API (/**)
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
