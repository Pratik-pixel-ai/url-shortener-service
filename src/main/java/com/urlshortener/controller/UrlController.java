package com.urlshortener.controller;

import com.urlshortener.dto.UrlDtos.*;
import com.urlshortener.model.Url;
import com.urlshortener.service.AnalyticsService;
import com.urlshortener.service.UrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller exposing URL management API endpoints.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "URL Management", description = "Create, read, update, and delete shortened URLs")
public class UrlController {

    private final UrlService urlService;
    private final AnalyticsService analyticsService;

    // ──────────────────────────────────────────────────────────
    // SHORTEN
    // ──────────────────────────────────────────────────────────

    @PostMapping("/api/v1/urls")
    @Operation(summary = "Shorten a URL", description = "Creates a new shortened URL with optional custom alias, expiry, and password.")
    public ResponseEntity<ApiResponse<UrlResponse>> shortenUrl(
            @Valid @RequestBody CreateUrlRequest request) {
        UrlResponse response = urlService.createUrl(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Short URL created successfully", response));
    }

    // ──────────────────────────────────────────────────────────
    // REDIRECT
    // ──────────────────────────────────────────────────────────

    @GetMapping("/{shortCode}")
    @Operation(summary = "Redirect to original URL", description = "Resolves the short code and redirects to the original URL.")
    public ResponseEntity<Void> redirect(
            @PathVariable String shortCode,
            @RequestParam(required = false) String password,
            HttpServletRequest request) {

        Url url = urlService.resolveUrl(shortCode);
        String redirectUrl = urlService.recordClickAndGetRedirectUrl(shortCode, password);
        analyticsService.recordClick(url, request);

        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", redirectUrl)
                .build();
    }

    // ──────────────────────────────────────────────────────────
    // INFO
    // ──────────────────────────────────────────────────────────

    @GetMapping("/api/v1/urls/{shortCode}")
    @Operation(summary = "Get URL info", description = "Returns metadata and statistics for a short URL.")
    public ResponseEntity<ApiResponse<UrlResponse>> getUrlInfo(@PathVariable String shortCode) {
        return ResponseEntity.ok(ApiResponse.success(urlService.getUrlInfo(shortCode)));
    }

    @GetMapping("/api/v1/users/{userId}/urls")
    @Operation(summary = "List user's URLs", description = "Returns paginated list of URLs created by a user.")
    public ResponseEntity<ApiResponse<Page<UrlResponse>>> getUserUrls(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy) {
        Page<UrlResponse> urls = urlService.getUserUrls(userId, page, size, sortBy);
        return ResponseEntity.ok(ApiResponse.success(urls));
    }

    @GetMapping("/api/v1/users/{userId}/stats")
    @Operation(summary = "Get user statistics", description = "Returns overall statistics for a user.")
    public ResponseEntity<ApiResponse<UserStatsResponse>> getUserStats(@PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.success(urlService.getUserStats(userId)));
    }

    @GetMapping("/api/v1/urls/trending")
    @Operation(summary = "Get trending URLs", description = "Returns the most-clicked URLs from the past 7 days.")
    public ResponseEntity<ApiResponse<List<UrlResponse>>> getTrending(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(urlService.getTrendingUrls(limit)));
    }

    // ──────────────────────────────────────────────────────────
    // UPDATE
    // ──────────────────────────────────────────────────────────

    @PutMapping("/api/v1/urls/{shortCode}")
    @Operation(summary = "Update a URL", description = "Updates title, description, expiry, or active status.")
    public ResponseEntity<ApiResponse<UrlResponse>> updateUrl(
            @PathVariable String shortCode,
            @RequestBody UpdateUrlRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        UrlResponse updated = urlService.updateUrl(shortCode, request, userId);
        return ResponseEntity.ok(ApiResponse.success("URL updated successfully", updated));
    }

    // ──────────────────────────────────────────────────────────
    // DELETE
    // ──────────────────────────────────────────────────────────

    @DeleteMapping("/api/v1/urls/{shortCode}")
    @Operation(summary = "Delete a URL", description = "Permanently deletes a short URL.")
    public ResponseEntity<ApiResponse<Void>> deleteUrl(
            @PathVariable String shortCode,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        urlService.deleteUrl(shortCode, userId);
        return ResponseEntity.ok(ApiResponse.success("URL deleted successfully", null));
    }
}
