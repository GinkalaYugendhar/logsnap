package com.gy.logsnap.service;

import com.gy.logsnap.dto.CommonDtos;
import com.gy.logsnap.dto.CommonDtos.DepartmentDto;
import com.gy.logsnap.dto.CommonDtos.DepartmentRequest;
import com.gy.logsnap.dto.CommonDtos.LabelValue;
import com.gy.logsnap.dto.DashboardDtos.AdminStats;
import com.gy.logsnap.entity.AttendanceStatus;
import com.gy.logsnap.entity.Department;
import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.AttendanceRepository;
import com.gy.logsnap.repository.DepartmentRepository;
import com.gy.logsnap.repository.EmployeeRepository;
import com.gy.logsnap.repository.LeaveRequestRepository;
import com.gy.logsnap.repository.PayrollRepository;
import com.gy.logsnap.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final List<AttendanceStatus> PRESENT = List.of(AttendanceStatus.PRESENT, AttendanceStatus.HALF_DAY);

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;
    private final ServiceRequestRepository requestRepository;
    private final PayrollRepository payrollRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AdminStats stats() {
        LocalDate today = LocalDate.now(clock);
        LocalDate weekStart = today.minusDays(6);

        Map<LocalDate, Long> presentByDate = new HashMap<>();
        for (Object[] row : attendanceRepository.countByDate(weekStart, today, PRESENT)) {
            presentByDate.put((LocalDate) row[0], (Long) row[1]);
        }
        List<LabelValue> attendanceTrend = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH);
        for (LocalDate d = weekStart; !d.isAfter(today); d = d.plusDays(1)) {
            attendanceTrend.add(new LabelValue(d.format(fmt), presentByDate.getOrDefault(d, 0L)));
        }

        List<LabelValue> headcount = employeeRepository.headcountByDepartment().stream()
                .map(r -> new LabelValue((String) r[0], ((Number) r[1]).doubleValue())).toList();

        List<LabelValue> payrollTrend = new ArrayList<>(payrollRepository.findTop6ByOrderByPayYearDescPayMonthDesc().stream()
                .map(p -> new LabelValue(Month.of(p.getPayMonth()).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                        + " " + p.getPayYear(), p.getTotalNet().doubleValue())).toList());
        Collections.reverse(payrollTrend);

        List<LabelValue> leaveByType = leaveRepository.daysByType(LeaveStatus.APPROVED,
                        LocalDate.of(today.getYear(), 1, 1), LocalDate.of(today.getYear(), 12, 31)).stream()
                .map(r -> new LabelValue(r[0].toString(), ((Number) r[1]).doubleValue())).toList();

        return new AdminStats(
                employeeRepository.count(),
                employeeRepository.countByActiveTrue(),
                departmentRepository.count(),
                presentByDate.getOrDefault(today, 0L),
                leaveRepository.findAllOverlapping(LeaveStatus.APPROVED, today, today).size(),
                leaveRepository.countByStatus(LeaveStatus.PENDING),
                requestRepository.countByStatusIn(List.of(RequestStatus.OPEN, RequestStatus.IN_PROGRESS)),
                headcount, attendanceTrend, payrollTrend, leaveByType);
    }

    // ------------------------------------------------------------- departments

    @Transactional(readOnly = true)
    public List<DepartmentDto> departments() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(d -> CommonDtos.toDto(d, employeeRepository.countByDepartmentId(d.getId()))).toList();
    }

    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest r) {
        if (departmentRepository.existsByNameIgnoreCase(r.name().trim())) {
            throw new ConflictException("A department with this name already exists");
        }
        Department d = departmentRepository.save(Department.builder()
                .name(r.name().trim()).description(r.description()).build());
        return CommonDtos.toDto(d, 0);
    }

    @Transactional
    public DepartmentDto updateDepartment(Long id, DepartmentRequest r) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Department", id));
        departmentRepository.findByNameIgnoreCase(r.name().trim()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("A department with this name already exists");
            }
        });
        d.setName(r.name().trim());
        d.setDescription(r.description());
        return CommonDtos.toDto(d, employeeRepository.countByDepartmentId(id));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department d = departmentRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Department", id));
        if (employeeRepository.countByDepartmentId(id) > 0) {
            throw new ConflictException("Move or remove the employees in this department first");
        }
        departmentRepository.delete(d);
    }
}
