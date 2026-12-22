package com.gy.logsnap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** A company-wide notice posted by HR. Pinned notices are listed first. */
@Entity
@Table(name = "announcements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 2000)
    private String body;

    /** Denormalised on purpose: the notice stays attributed even if the author is later deactivated. */
    @Column(name = "author_name", nullable = false, length = 150)
    private String authorName;

    @Builder.Default
    @Column(nullable = false)
    private boolean pinned = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
