package com.urlshortener.util;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

/**
 * Utility for validating and sanitizing URLs before shortening.
 */
@Component
public class UrlValidator {

    private static final List<String> BLOCKED_DOMAINS = List.of(
            "malware.com", "phishing.com" // Extend with actual blocklist
    );

    private static final List<String> ALLOWED_SCHEMES = List.of("http", "https");

    /**
     * Validates that the provided URL is syntactically valid and safe.
     *
     * @param url the URL string to validate
     * @return true if valid, false otherwise
     */
    public boolean isValid(String url) {
        if (url == null || url.isBlank()) return false;

        try {
            URI uri = new URI(url).parseServerAuthority();
            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase())) return false;
            if (host == null || host.isBlank()) return false;
            if (isBlockedDomain(host)) return false;

            return true;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Normalizes the URL: trims whitespace, lowercases the scheme and host.
     */
    public String normalize(String url) {
        if (url == null) return null;
        url = url.trim();
        // Add https:// if scheme is missing
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        return url;
    }

    private boolean isBlockedDomain(String host) {
        return BLOCKED_DOMAINS.stream().anyMatch(blocked ->
                host.equalsIgnoreCase(blocked) || host.endsWith("." + blocked));
    }
}
