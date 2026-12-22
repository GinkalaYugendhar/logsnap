package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    List<LeaveRequest> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    List<LeaveRequest> findByStatusOrderByCreatedAtDesc(LeaveStatus status);

    long countByStatus(LeaveStatus status);

    long countByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    /** Requests of one employee with the given status that intersect the date range. */
    @Query("select l from LeaveRequest l where l.employee.id = :employeeId and l.status = :status "
            + "and l.startDate <= :to and l.endDate >= :from")
    List<LeaveRequest> findOverlapping(@Param("employeeId") Long employeeId, @Param("status") LeaveStatus status,
                                       @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Requests of every employee with the given status that intersect the date range. */
    @Query("select l from LeaveRequest l join fetch l.employee where l.status = :status "
            + "and l.startDate <= :to and l.endDate >= :from")
    List<LeaveRequest> findAllOverlapping(@Param("status") LeaveStatus status,
                                          @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select count(l) from LeaveRequest l where l.employee.id = :employeeId and l.status in :statuses "
            + "and l.startDate <= :to and l.endDate >= :from")
    long countOverlapping(@Param("employeeId") Long employeeId, @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(l.days), 0) from LeaveRequest l where l.employee.id = :employeeId "
            + "and l.leaveType = :type and l.status in :statuses and l.startDate between :from and :to")
    Long sumDays(@Param("employeeId") Long employeeId, @Param("type") LeaveType type,
                 @Param("statuses") Collection<LeaveStatus> statuses,
                 @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Rows of {@code [LeaveType, Long]}: total days taken per type. */
    @Query("select l.leaveType, coalesce(sum(l.days), 0) from LeaveRequest l where l.status = :status "
            + "and l.startDate between :from and :to group by l.leaveType order by l.leaveType")
    List<Object[]> daysByType(@Param("status") LeaveStatus status,
                              @Param("from") LocalDate from, @Param("to") LocalDate to);
}
