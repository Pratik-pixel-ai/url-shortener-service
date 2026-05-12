package com.urlshortener.controller;

import com.urlshortener.dto.AnalyticsDto;
import com.urlshortener.dto.UrlDtos.ApiResponse;
import com.urlshortener.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing analytics endpoints.
 */
@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Click tracking and analytics for shortened URLs")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/{shortCode}")
    @Operation(
            summary = "Get analytics for a short URL",
            description = "Returns detailed click analytics including country, browser, device breakdown, and daily trend data."
    )
    public ResponseEntity<ApiResponse<AnalyticsDto>> getAnalytics(@PathVariable String shortCode) {
        AnalyticsDto analytics = analyticsService.getAnalytics(shortCode);
        return ResponseEntity.ok(ApiResponse.success(analytics));
    }
}
