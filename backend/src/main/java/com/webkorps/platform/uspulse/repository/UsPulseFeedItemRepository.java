package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseFeedItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UsPulseFeedItemRepository extends JpaRepository<UsPulseFeedItem, Long> {
    Optional<UsPulseFeedItem> findByExternalKey(String externalKey);

    @Modifying
    @Transactional
    @Query("update UsPulseFeedItem i set i.active = false where i.category = 'EMERGENCIES' and i.city.id = :cityId")
    void deactivateAlertsForCity(@Param("cityId") Long cityId);

    @Query(value = """
            SELECT i FROM UsPulseFeedItem i LEFT JOIN i.city c
            WHERE i.active = true AND (i.expiresAt IS NULL OR i.expiresAt > :now)
              AND (:category IS NULL OR i.category = :category)
              AND (:cityId IS NULL OR c.id = :cityId)
              AND (:bookmarkedOnly = false OR i.id IN :bookmarkedIds)
            ORDER BY CASE WHEN i.category = 'EMERGENCIES' THEN 0 ELSE 1 END,
                     i.publishedAt DESC, i.retrievedAt DESC
            """,
            countQuery = """
            SELECT COUNT(i) FROM UsPulseFeedItem i LEFT JOIN i.city c
            WHERE i.active = true AND (i.expiresAt IS NULL OR i.expiresAt > :now)
              AND (:category IS NULL OR i.category = :category)
              AND (:cityId IS NULL OR c.id = :cityId)
              AND (:bookmarkedOnly = false OR i.id IN :bookmarkedIds)
            """)
    Page<UsPulseFeedItem> searchFeed(@Param("category") String category,
                                     @Param("cityId") Long cityId,
                                     @Param("bookmarkedOnly") boolean bookmarkedOnly,
                                     @Param("bookmarkedIds") List<Long> bookmarkedIds,
                                     @Param("now") LocalDateTime now,
                                     Pageable pageable);
}
