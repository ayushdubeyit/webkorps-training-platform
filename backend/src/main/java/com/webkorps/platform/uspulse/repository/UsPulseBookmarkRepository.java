package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface UsPulseBookmarkRepository extends JpaRepository<UsPulseBookmark, Long> {
    boolean existsByUserIdAndFeedItemId(Long userId, Long feedItemId);
    void deleteByUserIdAndFeedItemId(Long userId, Long feedItemId);
    @Query("select b.feedItem.id from UsPulseBookmark b where b.user.id = :userId")
    List<Long> findFeedItemIdsByUserId(@Param("userId") Long userId);
    @Query("select b.feedItem.id from UsPulseBookmark b where b.user.id = :userId and b.feedItem.id in :itemIds")
    List<Long> findFeedItemIdsByUserIdAndFeedItemIds(@Param("userId") Long userId, @Param("itemIds") List<Long> itemIds);
}
