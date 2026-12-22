package com.gy.logsnap.service;

import com.gy.logsnap.dto.LeaveDtos.Apply;
import com.gy.logsnap.dto.LeaveDtos.Balance;
import com.gy.logsnap.dto.LeaveDtos.Response;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.LeaveRequest;
import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.LeaveType;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.LeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private static final List<LeaveStatus> ACTIVE = List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    private final LeaveRequestRepository repository;
    private final EmployeeService employeeService;
    private final HolidayService holidayService;
    private final Clock clock;

    @Transactional
    public Response apply(Long userId, Apply r) {
        Employee e = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);

        if (r.endDate().isBefore(r.startDate())) {
            throw new BadRequestException("End date cannot be before the start date");
        }
        if (r.startDate().getYear() != r.endDate().getYear()) {
            throw new BadRequestException("A leave request cannot span two calendar years. Please split it.");
        }
        if (r.startDate().isBefore(today.minusDays(30))) {
            throw new BadRequestException("Leave cannot be applied for dates older than 30 days");
        }
        if (r.endDate().isAfter(today.plusYears(1))) {
            throw new BadRequestException("Leave cannot be applied more than a year in advance");
        }
        if (r.startDate().isBefore(e.getDateOfJoining())) {
            throw new BadRequestException("Leave cannot start before your joining date");
        }
        int days = holidayService.countWorkingDays(r.startDate(), r.endDate());
        if (days == 0) {
            throw new BadRequestException("The selected dates contain no working days");
        }
        if (repository.countOverlapping(e.getId(), ACTIVE, r.startDate(), r.endDate()) > 0) {
            throw new ConflictException("You already have a leave request overlapping these dates");
        }
        Integer quota = r.leaveType().getAnnualQuota();
        if (quota != null) {
            int committed = committedDays(e.getId(), r.leaveType(), r.startDate().getYear());
            if (committed + days > quota) {
                throw new BadRequestException(String.format(
                        "Insufficient %s leave balance: %d day(s) available, %d requested",
                        r.leaveType().name().toLowerCase(), Math.max(0, quota - committed), days));
            }
        }
        LeaveRequest leave = repository.save(LeaveRequest.builder()
                .employee(e).leaveType(r.leaveType())
                .startDate(r.startDate()).endDate(r.endDate()).days(days)
                .reason(r.reason().trim()).status(LeaveStatus.PENDING).build());
        return toResponse(leave);
    }

    @Transactional(readOnly = true)
    public List<Response> mine(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        return repository.findByEmployeeIdOrderByCreatedAtDesc(e.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<Balance> balances(Long userId, Integer year) {
        Employee e = employeeService.requireByUserId(userId);
        int y = year == null ? LocalDate.now(clock).getYear() : year;
        return Arrays.stream(LeaveType.values()).map(type -> {
            long used = sum(e.getId(), type, LeaveStatus.APPROVED, y);
            long pending = sum(e.getId(), type, LeaveStatus.PENDING, y);
            Integer quota = type.getAnnualQuota();
            Integer available = quota == null ? null : (int) Math.max(0, quota - used - pending);
            return new Balance(type, quota, (int) used, (int) pending, available);
        }).toList();
    }

    @Transactional
    public Response cancel(Long userId, Long leaveId) {
        Employee e = employeeService.requireByUserId(userId);
        LeaveRequest leave = find(leaveId);
        if (!leave.getEmployee().getId().equals(e.getId())) {
            throw new ResourceNotFoundException("Leave request not found: " + leaveId);
        }
        boolean cancellable = leave.getStatus() == LeaveStatus.PENDING
                || (leave.getStatus() == LeaveStatus.APPROVED && leave.getStartDate().isAfter(LocalDate.now(clock)));
        if (!cancellable) {
            throw new BadRequestException("This leave request can no longer be cancelled");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        return toResponse(leave);
    }

    // ------------------------------------------------------------- admin

    @Transactional(readOnly = true)
    public List<Response> listAll(LeaveStatus status) {
        List<LeaveRequest> list = status == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByStatusOrderByCreatedAtDesc(status);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public Response approve(Long adminUserId, Long leaveId, String comment) {
        return review(adminUserId, leaveId, comment, LeaveStatus.APPROVED);
    }

    @Transactional
    public Response reject(Long adminUserId, Long leaveId, String comment) {
        return review(adminUserId, leaveId, comment, LeaveStatus.REJECTED);
    }

    private Response review(Long adminUserId, Long leaveId, String comment, LeaveStatus outcome) {
        Employee reviewer = employeeService.requireByUserId(adminUserId);
        LeaveRequest leave = find(leaveId);
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ConflictException("Only pending requests can be reviewed");
        }
        if (leave.getEmployee().getId().equals(reviewer.getId())) {
            throw new BadRequestException("You cannot review your own leave request");
        }
        leave.setStatus(outcome);
        leave.setReviewedBy(reviewer);
        leave.setReviewComment(comment == null || comment.isBlank() ? null : comment.trim());
        leave.setReviewedAt(Instant.now(clock));
        return toResponse(leave);
    }

    // ------------------------------------------------------------- helpers

    private LeaveRequest find(Long id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Leave request", id));
    }

    private int committedDays(Long employeeId, LeaveType type, int year) {
        return (int) (sum(employeeId, type, LeaveStatus.APPROVED, year) + sum(employeeId, type, LeaveStatus.PENDING, year));
    }

    private long sum(Long employeeId, LeaveType type, LeaveStatus status, int year) {
        Long v = repository.sumDays(employeeId, type, List.of(status), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return v == null ? 0 : v;
    }

    private Response toResponse(LeaveRequest l) {
        Employee e = l.getEmployee();
        return new Response(l.getId(), e.getId(), e.getFullName(), e.getEmployeeCode(), l.getLeaveType(),
                l.getStartDate(), l.getEndDate(), l.getDays(), l.getReason(), l.getStatus(),
                l.getReviewedBy() == null ? null : l.getReviewedBy().getFullName(),
                l.getReviewComment(), l.getCreatedAt(), l.getReviewedAt());
    }
}
