package com.gy.logsnap.repository;

import com.gy.logsnap.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    /** Pinned first, then newest first. */
    List<Announcement> findAllByOrderByPinnedDescCreatedAtDescIdDesc();

    List<Announcement> findTop3ByOrderByPinnedDescCreatedAtDescIdDesc();
}
