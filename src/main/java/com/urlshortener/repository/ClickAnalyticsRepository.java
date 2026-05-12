package com.urlshortener.repository;

import com.urlshortener.model.ClickAnalytics;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public interface ClickAnalyticsRepository extends JpaRepository<ClickAnalytics, Long> {

    List<ClickAnalytics> findByUrlId(Long urlId);

    long countByUrlId(Long urlId);

    long countByUrlIdAndClickedAtAfter(Long urlId, LocalDateTime since);

    @Query("SELECT c.country, COUNT(c) as count FROM ClickAnalytics c WHERE c.url.id = :urlId GROUP BY c.country ORDER BY count DESC")
    List<Object[]> countByCountryForUrl(@Param("urlId") Long urlId);

    @Query("SELECT c.browser, COUNT(c) as count FROM ClickAnalytics c WHERE c.url.id = :urlId GROUP BY c.browser ORDER BY count DESC")
    List<Object[]> countByBrowserForUrl(@Param("urlId") Long urlId);

    @Query("SELECT c.deviceType, COUNT(c) as count FROM ClickAnalytics c WHERE c.url.id = :urlId GROUP BY c.deviceType ORDER BY count DESC")
    List<Object[]> countByDeviceTypeForUrl(@Param("urlId") Long urlId);

    @Query("SELECT c.operatingSystem, COUNT(c) as count FROM ClickAnalytics c WHERE c.url.id = :urlId GROUP BY c.operatingSystem ORDER BY count DESC")
    List<Object[]> countByOsForUrl(@Param("urlId") Long urlId);

    @Query("SELECT FUNCTION('DATE', c.clickedAt), COUNT(c) FROM ClickAnalytics c " +
           "WHERE c.url.id = :urlId AND c.clickedAt >= :since GROUP BY FUNCTION('DATE', c.clickedAt) ORDER BY FUNCTION('DATE', c.clickedAt)")
    List<Object[]> dailyClicksForUrl(@Param("urlId") Long urlId, @Param("since") LocalDateTime since);

    @Query("SELECT c.referrer, COUNT(c) as count FROM ClickAnalytics c WHERE c.url.id = :urlId AND c.referrer IS NOT NULL GROUP BY c.referrer ORDER BY count DESC")
    List<Object[]> topReferrersForUrl(@Param("urlId") Long urlId, Pageable pageable);
}
