package com.urlshortener.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a shortened URL with full tracking metadata.
 */
@Entity
@Table(name = "urls", indexes = {
        @Index(name = "idx_short_code", columnList = "shortCode", unique = true),
        @Index(name = "idx_user_id", columnList = "userId"),
        @Index(name = "idx_expires_at", columnList = "expiresAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Url {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String originalUrl;

    @Column(nullable = false, unique = true, length = 20)
    private String shortCode;

    @Column(length = 100)
    private String customAlias;

    @Column(length = 100)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private Long clickCount = 0L;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean passwordProtected = false;

    @Column(length = 255)
    private String passwordHash;

    @Column(length = 100)
    private String userId;

    @Column(length = 100)
    private String userEmail;

    @Column
    private LocalDateTime expiresAt;

    @Column(length = 50)
    private String utmSource;

    @Column(length = 50)
    private String utmMedium;

    @Column(length = 100)
    private String utmCampaign;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime lastClickedAt;

    /**
     * Checks if this URL has expired.
     */
    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    /**
     * Increments the click count and updates last clicked timestamp.
     */
    public void recordClick() {
        this.clickCount++;
        this.lastClickedAt = LocalDateTime.now();
    }
}
