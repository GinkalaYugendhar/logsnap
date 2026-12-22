package com.gy.logsnap.service;

import com.gy.logsnap.dto.AttendanceDtos.Entry;
import com.gy.logsnap.dto.AttendanceDtos.Summary;
import com.gy.logsnap.dto.AttendanceDtos.Today;
import com.gy.logsnap.entity.Attendance;
import com.gy.logsnap.entity.AttendanceStatus;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.LeaveRequest;
import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.LeaveType;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.repository.AttendanceRepository;
import com.gy.logsnap.repository.EmployeeRepository;
import com.gy.logsnap.repository.LeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    /** Working fewer minutes than this counts as a half day. */
    static final int FULL_DAY_THRESHOLD_MINUTES = 240;

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRepository;
    private final EmployeeService employeeService;
    private final HolidayService holidayService;
    private final Clock clock;

    // ------------------------------------------------------------- swipe in / out

    @Transactional
    public Entry checkIn(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);

        var existing = attendanceRepository.findByEmployeeIdAndWorkDate(e.getId(), today);
        if (existing.isPresent()) {
            throw new ConflictException(existing.get().getCheckOut() == null
                    ? "You have already checked in today"
                    : "Your attendance for today is already complete");
        }
        if (!leaveRepository.findOverlapping(e.getId(), LeaveStatus.APPROVED, today, today).isEmpty()) {
            throw new BadRequestException("You are on approved leave today");
        }
        Attendance a = attendanceRepository.save(Attendance.builder()
                .employee(e).workDate(today).checkIn(now)
                .status(AttendanceStatus.PRESENT).workMinutes(0).build());
        return toEntry(a);
    }

    @Transactional
    public Entry checkOut(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);
        Attendance a = attendanceRepository.findByEmployeeIdAndWorkDate(e.getId(), today)
                .orElseThrow(() -> new BadRequestException("You have not checked in today"));
        if (a.getCheckOut() != null) {
            throw new ConflictException("You have already checked out today");
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        int minutes = (int) Math.max(0, Duration.between(a.getCheckIn(), now).toMinutes());
        a.setCheckOut(now);
        a.setWorkMinutes(minutes);
        a.setStatus(minutes >= FULL_DAY_THRESHOLD_MINUTES ? AttendanceStatus.PRESENT : AttendanceStatus.HALF_DAY);
        return toEntry(attendanceRepository.save(a));
    }

    @Transactional(readOnly = true)
    public Today today(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        LocalDate today = LocalDate.now(clock);
        var rec = attendanceRepository.findByEmployeeIdAndWorkDate(e.getId(), today);
        return new Today(rec.isPresent(), rec.map(a -> a.getCheckOut() != null).orElse(false),
                rec.map(this::toEntry).orElse(null), LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }

    // ------------------------------------------------------------- reports

    @Transactional(readOnly = true)
    public Summary month(Long userId, int year, int month) {
        if (month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        Employee e = employeeService.requireByUserId(userId);
        List<Entry> entries = buildMonth(e, YearMonth.of(year, month));
        int present = 0, half = 0, absent = 0, leave = 0, holidays = 0, weekends = 0;
        long minutes = 0;
        for (Entry en : entries) {
            switch (en.status()) {
                case PRESENT -> present++;
                case HALF_DAY -> half++;
                case ABSENT -> absent++;
                case ON_LEAVE -> leave++;
                case HOLIDAY -> holidays++;
                case WEEKEND -> weekends++;
            }
            if (en.workMinutes() != null) {
                minutes += en.workMinutes();
            }
        }
        return new Summary(year, month, present, half, absent, leave, holidays, weekends, minutes, entries);
    }

    /** Attendance of every active employee on one day (admin view). */
    @Transactional(readOnly = true)
    public List<Entry> daily(LocalDate date) {
        Map<Long, Attendance> records = attendanceRepository.findByDateWithEmployee(date).stream()
                .collect(Collectors.toMap(a -> a.getEmployee().getId(), Function.identity(), (a, b) -> a));
        Map<Long, List<LeaveRequest>> leaves = leaveRepository.findAllOverlapping(LeaveStatus.APPROVED, date, date)
                .stream().collect(Collectors.groupingBy(l -> l.getEmployee().getId()));
        Set<LocalDate> holidays = holidayService.blockingDates(date, date);
        LocalDate today = LocalDate.now(clock);

        List<Entry> out = new ArrayList<>();
        for (Employee e : employeeRepository.findByActiveTrueOrderByFirstNameAsc()) {
            if (e.getDateOfJoining().isAfter(date)) {
                continue;
            }
            Entry entry = resolve(e, date, records.get(e.getId()), holidays,
                    leaves.getOrDefault(e.getId(), List.of()), today, false);
            if (entry != null) {
                out.add(entry);
            }
        }
        return out;
    }

    /**
     * Loss-of-pay days in a month: absences, half days (0.5), approved unpaid leave and any days before joining.
     */
    @Transactional(readOnly = true)
    public BigDecimal lopDays(Employee e, YearMonth ym) {
        double lop = 0;
        for (Entry en : buildMonth(e, ym)) {
            if (en.status() == AttendanceStatus.ABSENT) {
                lop += 1;
            } else if (en.status() == AttendanceStatus.HALF_DAY) {
                lop += 0.5;
            }
        }
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        for (LeaveRequest l : leaveRepository.findOverlapping(e.getId(), LeaveStatus.APPROVED, from, to)) {
            if (l.getLeaveType() == LeaveType.UNPAID) {
                LocalDate s = l.getStartDate().isBefore(from) ? from : l.getStartDate();
                LocalDate en = l.getEndDate().isAfter(to) ? to : l.getEndDate();
                lop += holidayService.countWorkingDays(s, en);
            }
        }
        if (e.getDateOfJoining().isAfter(from) && !e.getDateOfJoining().isAfter(to)) {
            lop += e.getDateOfJoining().getDayOfMonth() - 1;
        }
        return BigDecimal.valueOf(lop).setScale(1, java.math.RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------- internals

    private List<Entry> buildMonth(Employee e, YearMonth ym) {
        LocalDate today = LocalDate.now(clock);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth().isAfter(today) ? today : ym.atEndOfMonth();
        if (to.isBefore(from)) {
            return List.of();
        }
        Map<LocalDate, Attendance> byDate = new HashMap<>();
        attendanceRepository.findByEmployeeIdAndWorkDateBetweenOrderByWorkDate(e.getId(), from, to)
                .forEach(a -> byDate.put(a.getWorkDate(), a));
        Set<LocalDate> holidays = holidayService.blockingDates(from, to);
        List<LeaveRequest> leaves = leaveRepository.findOverlapping(e.getId(), LeaveStatus.APPROVED, from, to);

        List<Entry> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.isBefore(e.getDateOfJoining())) {
                continue;
            }
            Entry entry = resolve(e, d, byDate.get(d), holidays, leaves, today, true);
            if (entry != null) {
                out.add(entry);
            }
        }
        return out;
    }

    private Entry resolve(Employee e, LocalDate d, Attendance rec, Set<LocalDate> holidays,
                          List<LeaveRequest> leaves, LocalDate today, boolean skipPendingToday) {
        if (rec != null) {
            return toEntry(rec);
        }
        AttendanceStatus status;
        if (HolidayService.isWeekend(d)) {
            status = AttendanceStatus.WEEKEND;
        } else if (holidays.contains(d)) {
            status = AttendanceStatus.HOLIDAY;
        } else if (leaves.stream().anyMatch(l -> !d.isBefore(l.getStartDate()) && !d.isAfter(l.getEndDate()))) {
            status = AttendanceStatus.ON_LEAVE;
        } else if (d.isAfter(today)) {
            return null;
        } else if (d.equals(today) && skipPendingToday) {
            return null;
        } else {
            status = AttendanceStatus.ABSENT;
        }
        return new Entry(null, e.getId(), e.getFullName(), e.getEmployeeCode(), d, null, null, status, null);
    }

    private Entry toEntry(Attendance a) {
        Employee e = a.getEmployee();
        return new Entry(a.getId(), e.getId(), e.getFullName(), e.getEmployeeCode(), a.getWorkDate(),
                a.getCheckIn(), a.getCheckOut(), a.getStatus(), a.getWorkMinutes());
    }
}
