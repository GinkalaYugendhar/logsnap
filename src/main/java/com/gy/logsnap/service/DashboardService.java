package com.gy.logsnap.service;

import com.gy.logsnap.dto.DashboardDtos.Celebration;
import com.gy.logsnap.dto.DashboardDtos.EmployeeDashboard;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.repository.EmployeeRepository;
import com.gy.logsnap.repository.KudosRepository;
import com.gy.logsnap.repository.LeaveRequestRepository;
import com.gy.logsnap.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int CELEBRATION_WINDOW_DAYS = 30;

    private final EmployeeService employeeService;
    private final EmployeeRepository employeeRepository;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final HolidayService holidayService;
    private final LeaveRequestRepository leaveRepository;
    private final ServiceRequestRepository requestRepository;
    private final KudosRepository kudosRepository;
    private final AnnouncementService announcementService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public EmployeeDashboard forEmployee(Long userId) {
        Employee me = employeeService.requireByUserId(userId);
        return new EmployeeDashboard(
                employeeService.getProfile(userId),
                attendanceService.today(userId),
                leaveService.balances(userId, null),
                payrollService.latestSlip(userId),
                holidayService.upcoming(),
                leaveRepository.countByEmployeeIdAndStatus(me.getId(), LeaveStatus.PENDING),
                requestRepository.countByEmployeeIdAndStatusIn(me.getId(),
                        List.of(RequestStatus.OPEN, RequestStatus.IN_PROGRESS)),
                kudosRepository.countByToEmployeeId(me.getId()),
                celebrations(),
                announcementService.latest());
    }

    /** Birthdays and work anniversaries falling in the next 30 days. */
    private List<Celebration> celebrations() {
        LocalDate today = LocalDate.now(clock);
        List<Celebration> out = new ArrayList<>();
        for (Employee e : employeeRepository.findByActiveTrueOrderByFirstNameAsc()) {
            if (e.getDateOfBirth() != null) {
                LocalDate next = nextOccurrence(e.getDateOfBirth(), today);
                if (within(next, today)) {
                    out.add(new Celebration(e.getId(), e.getFullName(), "BIRTHDAY", next, 0));
                }
            }
            LocalDate joined = e.getDateOfJoining();
            LocalDate next = nextOccurrence(joined, today);
            int years = next.getYear() - joined.getYear();
            if (years >= 1 && within(next, today)) {
                out.add(new Celebration(e.getId(), e.getFullName(), "ANNIVERSARY", next, years));
            }
        }
        out.sort(Comparator.comparing(Celebration::date).thenComparing(Celebration::name));
        return out.size() > 10 ? out.subList(0, 10) : out;
    }

    static LocalDate nextOccurrence(LocalDate original, LocalDate today) {
        LocalDate candidate = safeWithYear(original, today.getYear());
        return candidate.isBefore(today) ? safeWithYear(original, today.getYear() + 1) : candidate;
    }

    private static LocalDate safeWithYear(LocalDate date, int year) {
        if (date.getMonthValue() == 2 && date.getDayOfMonth() == 29 && !java.time.Year.isLeap(year)) {
            return LocalDate.of(year, 2, 28);
        }
        return date.withYear(year);
    }

    private static boolean within(LocalDate date, LocalDate today) {
        return !date.isAfter(today.plusDays(CELEBRATION_WINDOW_DAYS));
    }
}
