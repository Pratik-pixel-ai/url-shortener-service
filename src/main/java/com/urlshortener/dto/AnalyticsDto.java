package com.urlshortener.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * DTO for analytics data returned to clients.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyticsDto {

    private Long urlId;
    private String shortCode;
    private String shortUrl;
    private String originalUrl;

    private long totalClicks;
    private long clicksLast24h;
    private long clicksLast7d;
    private long clicksLast30d;

    private Map<String, Long> clicksByCountry;
    private Map<String, Long> clicksByBrowser;
    private Map<String, Long> clicksByDevice;
    private Map<String, Long> clicksByOs;
    private Map<String, Long> clicksByReferrer;

    private List<DailyClicks> dailyClicks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyClicks {
        private String date;
        private long clicks;
    }
}
