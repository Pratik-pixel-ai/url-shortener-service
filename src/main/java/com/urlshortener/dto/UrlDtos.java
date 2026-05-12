package com.urlshortener.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DTO classes for URL creation, response, and analytics.
 */
public class UrlDtos {

    // ──────────────────────────────────────────────────────────
    // REQUEST DTOs
    // ──────────────────────────────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateUrlRequest {

        @NotBlank(message = "Original URL must not be blank")
        @Size(max = 2048, message = "URL must be at most 2048 characters")
        private String originalUrl;

        @Size(max = 50, message = "Custom alias must be at most 50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9_-]*$", message = "Alias may only contain letters, digits, hyphens, and underscores")
        private String customAlias;

        @Size(max = 100, message = "Title must be at most 100 characters")
        private String title;

        @Size(max = 500, message = "Description must be at most 500 characters")
        private String description;

        private LocalDateTime expiresAt;

        private String userId;
        private String userEmail;
        private String password;

        private String utmSource;
        private String utmMedium;
        private String utmCampaign;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateUrlRequest {

        @Size(max = 100, message = "Title must be at most 100 characters")
        private String title;

        @Size(max = 500, message = "Description must be at most 500 characters")
        private String description;

        private LocalDateTime expiresAt;
        private Boolean active;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PasswordRequest {
        @NotBlank
        private String password;
    }

    // ──────────────────────────────────────────────────────────
    // RESPONSE DTOs
    // ──────────────────────────────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UrlResponse {

        private Long id;
        private String originalUrl;
        private String shortCode;
        private String shortUrl;
        private String customAlias;
        private String title;
        private String description;
        private Long clickCount;
        private boolean active;
        private boolean passwordProtected;
        private String userId;
        private LocalDateTime expiresAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime lastClickedAt;
        private String utmSource;
        private String utmMedium;
        private String utmCampaign;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserStatsResponse {
        private String userId;
        private long totalUrls;
        private long activeUrls;
        private long totalClicks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;

        public static <T> ApiResponse<T> success(T data) {
            return ApiResponse.<T>builder().success(true).data(data).build();
        }

        public static <T> ApiResponse<T> success(String message, T data) {
            return ApiResponse.<T>builder().success(true).message(message).data(data).build();
        }

        public static <T> ApiResponse<T> error(String message) {
            return ApiResponse.<T>builder().success(false).message(message).build();
        }
    }
}
