package com.urlshortener.service;

import com.urlshortener.dto.AnalyticsDto;
import com.urlshortener.dto.AnalyticsDto.DailyClicks;
import com.urlshortener.exception.UrlShortenerExceptions.UrlNotFoundException;
import com.urlshortener.model.ClickAnalytics;
import com.urlshortener.model.Url;
import com.urlshortener.repository.ClickAnalyticsRepository;
import com.urlshortener.repository.UrlRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for recording click events and building analytics reports.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final ClickAnalyticsRepository clickAnalyticsRepository;
    private final UrlRepository urlRepository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    /**
     * Asynchronously records a click event with full metadata.
     */
    @Async
    @Transactional
    public void recordClick(Url url, HttpServletRequest request) {
        try {
            String userAgent = request.getHeader("User-Agent");
            String referrer = request.getHeader("Referer");
            String ipAddress = extractIp(request);

            ClickAnalytics click = ClickAnalytics.builder()
                    .url(url)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .browser(parseBrowser(userAgent))
                    .operatingSystem(parseOs(userAgent))
                    .deviceType(parseDevice(userAgent))
                    .referrer(referrer)
                    .utmSource(request.getParameter("utm_source"))
                    .utmMedium(request.getParameter("utm_medium"))
                    .utmCampaign(request.getParameter("utm_campaign"))
                    .build();

            clickAnalyticsRepository.save(click);
        } catch (Exception e) {
            log.error("Failed to record analytics for URL {}: {}", url.getShortCode(), e.getMessage());
        }
    }

    /**
     * Builds a complete analytics report for a given short code.
     */
    public AnalyticsDto getAnalytics(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No URL found for code: " + shortCode));

        Long urlId = url.getId();
        LocalDateTime now = LocalDateTime.now();

        long total = clickAnalyticsRepository.countByUrlId(urlId);
        long last24h = clickAnalyticsRepository.countByUrlIdAndClickedAtAfter(urlId, now.minusHours(24));
        long last7d = clickAnalyticsRepository.countByUrlIdAndClickedAtAfter(urlId, now.minusDays(7));
        long last30d = clickAnalyticsRepository.countByUrlIdAndClickedAtAfter(urlId, now.minusDays(30));

        Map<String, Long> byCountry = toMap(clickAnalyticsRepository.countByCountryForUrl(urlId));
        Map<String, Long> byBrowser = toMap(clickAnalyticsRepository.countByBrowserForUrl(urlId));
        Map<String, Long> byDevice = toMap(clickAnalyticsRepository.countByDeviceTypeForUrl(urlId));
        Map<String, Long> byOs = toMap(clickAnalyticsRepository.countByOsForUrl(urlId));
        Map<String, Long> byReferrer = toMap(
                clickAnalyticsRepository.topReferrersForUrl(urlId, PageRequest.of(0, 10)));

        List<DailyClicks> daily = clickAnalyticsRepository
                .dailyClicksForUrl(urlId, now.minusDays(30))
                .stream()
                .map(row -> DailyClicks.builder()
                        .date(row[0].toString())
                        .clicks(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());

        return AnalyticsDto.builder()
                .urlId(urlId)
                .shortCode(shortCode)
                .shortUrl(baseUrl + "/" + shortCode)
                .originalUrl(url.getOriginalUrl())
                .totalClicks(total)
                .clicksLast24h(last24h)
                .clicksLast7d(last7d)
                .clicksLast30d(last30d)
                .clicksByCountry(byCountry)
                .clicksByBrowser(byBrowser)
                .clicksByDevice(byDevice)
                .clicksByOs(byOs)
                .clicksByReferrer(byReferrer)
                .dailyClicks(daily)
                .build();
    }

    // ──────────────────────────────────────────────────────────
    // PARSE HELPERS
    // ──────────────────────────────────────────────────────────

    private String extractIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String parseBrowser(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Edg/")) return "Edge";
        if (ua.contains("Chrome")) return "Chrome";
        if (ua.contains("Firefox")) return "Firefox";
        if (ua.contains("Safari")) return "Safari";
        if (ua.contains("Opera") || ua.contains("OPR")) return "Opera";
        if (ua.contains("MSIE") || ua.contains("Trident")) return "Internet Explorer";
        return "Other";
    }

    private String parseOs(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Windows")) return "Windows";
        if (ua.contains("Mac OS X")) return "macOS";
        if (ua.contains("Linux")) return "Linux";
        if (ua.contains("Android")) return "Android";
        if (ua.contains("iPhone") || ua.contains("iPad")) return "iOS";
        return "Other";
    }

    private String parseDevice(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Mobi") || ua.contains("Android") && !ua.contains("Tablet")) return "MOBILE";
        if (ua.contains("Tablet") || ua.contains("iPad")) return "TABLET";
        return "DESKTOP";
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Object[] row : rows) {
            String key = row[0] != null ? row[0].toString() : "Unknown";
            long count = ((Number) row[1]).longValue();
            map.put(key, count);
        }
        return map;
    }
}
