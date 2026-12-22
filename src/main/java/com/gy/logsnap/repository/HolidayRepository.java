package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {

    List<Holiday> findByHolidayDateBetweenOrderByHolidayDate(LocalDate from, LocalDate to);

    List<Holiday> findTop5ByHolidayDateGreaterThanEqualOrderByHolidayDate(LocalDate date);

    boolean existsByHolidayDate(LocalDate date);
}
