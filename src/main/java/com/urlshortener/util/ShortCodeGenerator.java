package com.urlshortener.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Utility for generating unique short codes using Base62 encoding.
 * Generates 6–8 character codes from [a-zA-Z0-9].
 */
@Component
public class ShortCodeGenerator {

    private static final String CHARSET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int DEFAULT_LENGTH = 7;
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Generates a random short code of the default length.
     */
    public String generate() {
        return generate(DEFAULT_LENGTH);
    }

    /**
     * Generates a random short code of the specified length.
     */
    public String generate(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CHARSET.charAt(RANDOM.nextInt(CHARSET.length())));
        }
        return sb.toString();
    }

    /**
     * Encodes a numeric ID to Base62 for a deterministic short code.
     */
    public String encodeBase62(long id) {
        if (id == 0) return String.valueOf(CHARSET.charAt(0));
        StringBuilder sb = new StringBuilder();
        while (id > 0) {
            sb.insert(0, CHARSET.charAt((int) (id % 62)));
            id /= 62;
        }
        return sb.toString();
    }

    /**
     * Validates that a custom alias contains only allowed characters.
     */
    public boolean isValidAlias(String alias) {
        return alias != null && alias.matches("^[a-zA-Z0-9_-]{3,50}$");
    }
}
