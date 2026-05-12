package com.urlshortener.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a single click/visit event for analytics tracking.
 */
@Entity
@Table(name = "click_analytics", indexes = {
        @Index(name = "idx_url_id", columnList = "url_id"),
        @Index(name = "idx_clicked_at", columnList = "clickedAt"),
        @Index(name = "idx_country", columnList = "country")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClickAnalytics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "url_id", nullable = false)
    private Url url;

    @Column(length = 45)
    private String ipAddress;

    @Column(length = 100)
    private String userAgent;

    @Column(length = 100)
    private String browser;

    @Column(length = 100)
    private String operatingSystem;

    @Column(length = 20)
    private String deviceType; // DESKTOP, MOBILE, TABLET

    @Column(length = 100)
    private String country;

    @Column(length = 100)
    private String city;

    @Column(length = 10)
    private String language;

    @Column(length = 2048)
    private String referrer;

    @Column(length = 50)
    private String utmSource;

    @Column(length = 50)
    private String utmMedium;

    @Column(length = 100)
    private String utmCampaign;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime clickedAt;
}
