package com.webkorps.platform.uspulse.entity;

import com.webkorps.platform.identity.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "us_pulse_bookmarks", uniqueConstraints = @UniqueConstraint(name = "uk_us_pulse_bookmark_user_item", columnNames = {"user_id", "feed_item_id"}))
@Getter @Setter @NoArgsConstructor
public class UsPulseBookmark {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feed_item_id", nullable = false)
    private UsPulseFeedItem feedItem;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
