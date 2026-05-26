package com.example.intelligent_scheduler.presentation.common.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiResponse<T>{
        private int status;
        private String message;
        private T data;
        public static <T> ApiResponse<T> success(T data) {
                return ApiResponse.<T>builder()
                        .status(200)
                        .message("Success")
                        .data(data)
                        .build();
        }
}
