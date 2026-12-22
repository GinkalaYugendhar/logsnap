package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    List<Attendance> findByEmployeeIdAndWorkDateBetweenOrderByWorkDate(Long employeeId, LocalDate from, LocalDate to);

    @Query("select a from Attendance a join fetch a.employee where a.workDate = :date")
    List<Attendance> findByDateWithEmployee(@Param("date") LocalDate date);

    /** Rows of {@code [LocalDate, Long]}: number of employees with one of the statuses per day. */
    @Query("select a.workDate, count(a) from Attendance a "
            + "where a.workDate between :from and :to and a.status in :statuses "
            + "group by a.workDate order by a.workDate")
    List<Object[]> countByDate(@Param("from") LocalDate from, @Param("to") LocalDate to,
                               @Param("statuses") Collection<AttendanceStatus> statuses);
}
