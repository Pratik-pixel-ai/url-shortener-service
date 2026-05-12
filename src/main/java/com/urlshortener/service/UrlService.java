package com.urlshortener.service;

import com.urlshortener.dto.UrlDtos.*;
import com.urlshortener.exception.UrlShortenerExceptions.*;
import com.urlshortener.model.Url;
import com.urlshortener.repository.UrlRepository;
import com.urlshortener.util.ShortCodeGenerator;
import com.urlshortener.util.UrlValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Core service for creating, resolving, and managing shortened URLs.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UrlService {

    private final UrlRepository urlRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlValidator urlValidator;
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.max-retries:5}")
    private int maxRetries;

    // ──────────────────────────────────────────────────────────
    // CREATE
    // ──────────────────────────────────────────────────────────

    /**
     * Creates a shortened URL from the given request.
     */
    @Transactional
    public UrlResponse createUrl(CreateUrlRequest request) {
        String originalUrl = urlValidator.normalize(request.getOriginalUrl());

        if (!urlValidator.isValid(originalUrl)) {
            throw new InvalidUrlException("Invalid or unsafe URL: " + originalUrl);
        }

        // Resolve short code: custom alias takes precedence
        String shortCode;
        if (request.getCustomAlias() != null && !request.getCustomAlias().isBlank()) {
            shortCode = request.getCustomAlias().trim();
            if (!shortCodeGenerator.isValidAlias(shortCode)) {
                throw new InvalidUrlException("Custom alias must be 3–50 alphanumeric characters (hyphens/underscores allowed).");
            }
            if (urlRepository.existsByShortCode(shortCode) || urlRepository.existsByCustomAlias(shortCode)) {
                throw new AliasAlreadyExistsException("Alias '" + shortCode + "' is already taken.");
            }
        } else {
            shortCode = generateUniqueCode();
        }

        String passwordHash = null;
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            passwordHash = passwordEncoder.encode(request.getPassword());
        }

        Url url = Url.builder()
                .originalUrl(originalUrl)
                .shortCode(shortCode)
                .customAlias(request.getCustomAlias())
                .title(request.getTitle())
                .description(request.getDescription())
                .userId(request.getUserId())
                .userEmail(request.getUserEmail())
                .expiresAt(request.getExpiresAt())
                .passwordProtected(passwordHash != null)
                .passwordHash(passwordHash)
                .utmSource(request.getUtmSource())
                .utmMedium(request.getUtmMedium())
                .utmCampaign(request.getUtmCampaign())
                .build();

        url = urlRepository.save(url);
        log.info("Created short URL: {} → {}", shortCode, originalUrl);
        return toResponse(url);
    }

    // ──────────────────────────────────────────────────────────
    // RESOLVE
    // ──────────────────────────────────────────────────────────

    /**
     * Resolves a short code to its original URL. Validates expiry and active status.
     */
    @Cacheable(value = "urls", key = "#shortCode")
    public Url resolveUrl(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No URL found for code: " + shortCode));

        if (!url.isActive()) {
            throw new UrlInactiveException("This link has been deactivated.");
        }
        if (url.isExpired()) {
            throw new UrlExpiredException("This link has expired.");
        }

        return url;
    }

    /**
     * Records a click for the given URL and returns the original URL for redirect.
     */
    @Transactional
    @CacheEvict(value = "urls", key = "#shortCode")
    public String recordClickAndGetRedirectUrl(String shortCode, String password) {
        Url url = resolveUrl(shortCode);

        if (url.isPasswordProtected()) {
            if (password == null || !passwordEncoder.matches(password, url.getPasswordHash())) {
                throw new InvalidPasswordException("Incorrect or missing password for this link.");
            }
        }

        urlRepository.incrementClickCount(url.getId(), LocalDateTime.now());
        return buildRedirectUrl(url);
    }

    // ──────────────────────────────────────────────────────────
    // READ
    // ──────────────────────────────────────────────────────────

    public UrlResponse getUrlInfo(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No URL found for code: " + shortCode));
        return toResponse(url);
    }

    public Page<UrlResponse> getUserUrls(String userId, int page, int size, String sortBy) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sortBy));
        return urlRepository.findByUserId(userId, pageRequest).map(this::toResponse);
    }

    public List<UrlResponse> getTrendingUrls(int limit) {
        LocalDateTime since = LocalDateTime.now().minusDays(7);
        return urlRepository.findTrendingUrls(since, PageRequest.of(0, limit))
                .stream().map(this::toResponse).toList();
    }

    public UserStatsResponse getUserStats(String userId) {
        long total = urlRepository.countByUserId(userId);
        Page<Url> activeUrls = urlRepository.findByUserIdAndActive(userId, true, PageRequest.of(0, 1));
        Long clicks = urlRepository.sumClicksByUserId(userId);

        return UserStatsResponse.builder()
                .userId(userId)
                .totalUrls(total)
                .activeUrls(activeUrls.getTotalElements())
                .totalClicks(clicks != null ? clicks : 0)
                .build();
    }

    // ──────────────────────────────────────────────────────────
    // UPDATE
    // ──────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "urls", key = "#shortCode")
    public UrlResponse updateUrl(String shortCode, UpdateUrlRequest request, String requestingUserId) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No URL found for code: " + shortCode));

        if (requestingUserId != null && !requestingUserId.equals(url.getUserId())) {
            throw new UnauthorizedAccessException("You do not have permission to modify this URL.");
        }

        if (request.getTitle() != null) url.setTitle(request.getTitle());
        if (request.getDescription() != null) url.setDescription(request.getDescription());
        if (request.getExpiresAt() != null) url.setExpiresAt(request.getExpiresAt());
        if (request.getActive() != null) url.setActive(request.getActive());

        return toResponse(urlRepository.save(url));
    }

    // ──────────────────────────────────────────────────────────
    // DELETE
    // ──────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "urls", key = "#shortCode")
    public void deleteUrl(String shortCode, String requestingUserId) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("No URL found for code: " + shortCode));

        if (requestingUserId != null && !requestingUserId.equals(url.getUserId())) {
            throw new UnauthorizedAccessException("You do not have permission to delete this URL.");
        }

        urlRepository.delete(url);
        log.info("Deleted short URL: {}", shortCode);
    }

    // ──────────────────────────────────────────────────────────
    // SCHEDULED CLEANUP
    // ──────────────────────────────────────────────────────────

    @Scheduled(cron = "0 0 * * * *") // Every hour
    @Transactional
    public void deactivateExpiredUrls() {
        int count = urlRepository.deactivateExpiredUrls(LocalDateTime.now());
        if (count > 0) {
            log.info("Deactivated {} expired URLs", count);
        }
    }

    // ──────────────────────────────────────────────────────────
    // HELPERS
    // ──────────────────────────────────────────────────────────

    private String generateUniqueCode() {
        for (int i = 0; i < maxRetries; i++) {
            String code = shortCodeGenerator.generate();
            if (!urlRepository.existsByShortCode(code)) return code;
        }
        throw new RuntimeException("Failed to generate a unique short code after " + maxRetries + " attempts.");
    }

    private String buildRedirectUrl(Url url) {
        String target = url.getOriginalUrl();
        StringBuilder sb = new StringBuilder(target);
        boolean hasQuery = target.contains("?");

        if (url.getUtmSource() != null) {
            sb.append(hasQuery ? "&" : "?").append("utm_source=").append(url.getUtmSource());
            hasQuery = true;
        }
        if (url.getUtmMedium() != null) {
            sb.append(hasQuery ? "&" : "?").append("utm_medium=").append(url.getUtmMedium());
            hasQuery = true;
        }
        if (url.getUtmCampaign() != null) {
            sb.append(hasQuery ? "&" : "?").append("utm_campaign=").append(url.getUtmCampaign());
        }

        return sb.toString();
    }

    public UrlResponse toResponse(Url url) {
        return UrlResponse.builder()
                .id(url.getId())
                .originalUrl(url.getOriginalUrl())
                .shortCode(url.getShortCode())
                .shortUrl(baseUrl + "/" + url.getShortCode())
                .customAlias(url.getCustomAlias())
                .title(url.getTitle())
                .description(url.getDescription())
                .clickCount(url.getClickCount())
                .active(url.isActive())
                .passwordProtected(url.isPasswordProtected())
                .userId(url.getUserId())
                .expiresAt(url.getExpiresAt())
                .createdAt(url.getCreatedAt())
                .updatedAt(url.getUpdatedAt())
                .lastClickedAt(url.getLastClickedAt())
                .utmSource(url.getUtmSource())
                .utmMedium(url.getUtmMedium())
                .utmCampaign(url.getUtmCampaign())
                .build();
    }
}
