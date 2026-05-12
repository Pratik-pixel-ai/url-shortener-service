package com.urlshortener.repository;

import com.urlshortener.model.Url;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortCode(String shortCode);

    Optional<Url> findByCustomAlias(String customAlias);

    boolean existsByShortCode(String shortCode);

    boolean existsByCustomAlias(String customAlias);

    Page<Url> findByUserId(String userId, Pageable pageable);

    Page<Url> findByUserIdAndActive(String userId, boolean active, Pageable pageable);

    List<Url> findByExpiresAtBeforeAndActive(LocalDateTime now, boolean active);

    @Query("SELECT u FROM Url u WHERE u.userId = :userId ORDER BY u.clickCount DESC")
    List<Url> findTopUrlsByUserId(@Param("userId") String userId, Pageable pageable);

    @Query("SELECT u FROM Url u WHERE u.createdAt >= :since AND u.active = true ORDER BY u.clickCount DESC")
    List<Url> findTrendingUrls(@Param("since") LocalDateTime since, Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Url u SET u.clickCount = u.clickCount + 1, u.lastClickedAt = :now WHERE u.id = :id")
    void incrementClickCount(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying
    @Transactional
    @Query("UPDATE Url u SET u.active = false WHERE u.expiresAt < :now AND u.active = true")
    int deactivateExpiredUrls(@Param("now") LocalDateTime now);

    @Query("SELECT COUNT(u) FROM Url u WHERE u.userId = :userId")
    long countByUserId(@Param("userId") String userId);

    @Query("SELECT SUM(u.clickCount) FROM Url u WHERE u.userId = :userId")
    Long sumClicksByUserId(@Param("userId") String userId);
}
