package com.gy.logsnap.service;

import com.gy.logsnap.dto.PayrollDtos.MonthRow;
import com.gy.logsnap.dto.PayrollDtos.PayrollDto;
import com.gy.logsnap.dto.PayrollDtos.RunRequest;
import com.gy.logsnap.dto.PayrollDtos.SlipDto;
import com.gy.logsnap.dto.PayrollDtos.YtdReport;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.Payroll;
import com.gy.logsnap.entity.SalarySlip;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.EmployeeRepository;
import com.gy.logsnap.repository.PayrollRepository;
import com.gy.logsnap.repository.SalarySlipRepository;
import com.gy.logsnap.service.PayrollCalculator.SalaryBreakdown;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final SalarySlipRepository slipRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeService employeeService;
    private final AttendanceService attendanceService;
    private final PayrollCalculator calculator;
    private final Clock clock;

    // ------------------------------------------------------------- admin

    /** Generates slips for every active employee with a salary. Review them, then publish. */
    @Transactional
    public PayrollDto run(RunRequest r) {
        YearMonth ym = YearMonth.of(r.year(), r.month());
        if (ym.isAfter(YearMonth.now(clock))) {
            throw new BadRequestException("Payroll cannot be processed for a future month");
        }
        if (payrollRepository.findByPayYearAndPayMonth(r.year(), r.month()).isPresent()) {
            throw new ConflictException("Payroll for " + period(r.month(), r.year()) + " already exists");
        }
        List<Employee> eligible = employeeRepository.findByActiveTrueOrderByFirstNameAsc().stream()
                .filter(e -> !e.getDateOfJoining().isAfter(ym.atEndOfMonth()))
                .filter(e -> e.getAnnualCtc().signum() > 0)
                .toList();
        if (eligible.isEmpty()) {
            throw new BadRequestException("No active employees with a salary to process for this month");
        }

        Payroll payroll = payrollRepository.save(Payroll.builder()
                .payMonth(r.month()).payYear(r.year()).status(Payroll.Status.PROCESSED)
                .employeeCount(0).totalGross(BigDecimal.ZERO).totalNet(BigDecimal.ZERO)
                .processedAt(Instant.now(clock)).build());

        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;
        for (Employee e : eligible) {
            BigDecimal lop = attendanceService.lopDays(e, ym);
            SalaryBreakdown s = calculator.calculate(e.getAnnualCtc(), lop, ym.lengthOfMonth());
            slipRepository.save(SalarySlip.builder()
                    .payroll(payroll).employee(e).payMonth(r.month()).payYear(r.year())
                    .daysInMonth(ym.lengthOfMonth()).lopDays(lop)
                    .basic(s.basic()).hra(s.hra()).specialAllowance(s.specialAllowance()).gross(s.gross())
                    .pf(s.pf()).professionalTax(s.professionalTax()).incomeTax(s.incomeTax())
                    .lopDeduction(s.lopDeduction()).totalDeductions(s.totalDeductions()).netPay(s.netPay())
                    .generatedAt(Instant.now(clock)).build());
            totalGross = totalGross.add(s.gross());
            totalNet = totalNet.add(s.netPay());
        }
        payroll.setEmployeeCount(eligible.size());
        payroll.setTotalGross(totalGross);
        payroll.setTotalNet(totalNet);
        return toDto(payroll);
    }

    @Transactional
    public PayrollDto publish(Long payrollId) {
        Payroll p = find(payrollId);
        if (p.getStatus() == Payroll.Status.PUBLISHED) {
            throw new ConflictException("Payroll is already published");
        }
        p.setStatus(Payroll.Status.PUBLISHED);
        p.setPublishedAt(Instant.now(clock));
        return toDto(p);
    }

    /** Unpublished payrolls can be discarded and re-run. */
    @Transactional
    public void delete(Long payrollId) {
        Payroll p = find(payrollId);
        if (p.getStatus() == Payroll.Status.PUBLISHED) {
            throw new ConflictException("A published payroll cannot be deleted");
        }
        slipRepository.deleteByPayrollId(p.getId());
        payrollRepository.delete(p);
    }

    @Transactional(readOnly = true)
    public List<PayrollDto> listPayrolls() {
        return payrollRepository.findAllByOrderByPayYearDescPayMonthDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SlipDto> slipsOf(Long payrollId) {
        find(payrollId);
        return slipRepository.findByPayrollIdOrderByEmployeeFirstNameAsc(payrollId).stream().map(this::toSlipDto).toList();
    }

    // ------------------------------------------------------------- employee

    @Transactional(readOnly = true)
    public List<SlipDto> mySlips(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        return publishedSlips(e.getId()).stream().map(this::toSlipDto).toList();
    }

    @Transactional(readOnly = true)
    public SlipDto latestSlip(Long userId) {
        Employee e = employeeService.requireByUserId(userId);
        return publishedSlips(e.getId()).stream().findFirst().map(this::toSlipDto).orElse(null);
    }

    @Transactional(readOnly = true)
    public SlipDto getSlip(Long userId, boolean admin, Long slipId) {
        SalarySlip slip = slipRepository.findWithDetailsById(slipId)
                .orElseThrow(() -> ResourceNotFoundException.of("Salary slip", slipId));
        if (!admin) {
            Employee e = employeeService.requireByUserId(userId);
            if (!slip.getEmployee().getId().equals(e.getId())) {
                throw new AccessDeniedException("You can only view your own salary slips");
            }
            if (slip.getPayroll().getStatus() != Payroll.Status.PUBLISHED) {
                throw new ResourceNotFoundException("Salary slip not found: " + slipId);
            }
        }
        return toSlipDto(slip);
    }

    /** Year-to-date report for an Indian financial year (April to March). */
    @Transactional(readOnly = true)
    public YtdReport ytd(Long userId, String financialYear) {
        Employee e = employeeService.requireByUserId(userId);
        int startYear = TaxService.startYear(financialYear);
        List<MonthRow> rows = new ArrayList<>();
        BigDecimal gross = BigDecimal.ZERO, ded = BigDecimal.ZERO, tax = BigDecimal.ZERO, net = BigDecimal.ZERO;
        for (SalarySlip s : slipsForFinancialYear(e.getId(), startYear)) {
            rows.add(new MonthRow(s.getPayMonth(), s.getPayYear(), period(s.getPayMonth(), s.getPayYear()),
                    s.getGross(), s.getTotalDeductions(), s.getIncomeTax(), s.getNetPay()));
            gross = gross.add(s.getGross());
            ded = ded.add(s.getTotalDeductions());
            tax = tax.add(s.getIncomeTax());
            net = net.add(s.getNetPay());
        }
        return new YtdReport(financialYear, rows, gross, ded, tax, net);
    }

    /** Published slips of the employee in a financial year, oldest first. */
    List<SalarySlip> slipsForFinancialYear(Long employeeId, int startYear) {
        return publishedSlips(employeeId).stream()
                .filter(s -> (s.getPayYear() == startYear && s.getPayMonth() >= 4)
                        || (s.getPayYear() == startYear + 1 && s.getPayMonth() <= 3))
                .sorted(Comparator.comparingInt(SalarySlip::getPayYear).thenComparingInt(SalarySlip::getPayMonth))
                .toList();
    }

    // ------------------------------------------------------------- helpers

    private List<SalarySlip> publishedSlips(Long employeeId) {
        return slipRepository.findByEmployeeIdAndPayrollStatusOrderByPayYearDescPayMonthDesc(
                employeeId, Payroll.Status.PUBLISHED);
    }

    private Payroll find(Long id) {
        return payrollRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Payroll", id));
    }

    static String period(int month, int year) {
        return Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year;
    }

    private PayrollDto toDto(Payroll p) {
        return new PayrollDto(p.getId(), p.getPayMonth(), p.getPayYear(), period(p.getPayMonth(), p.getPayYear()),
                p.getStatus(), p.getEmployeeCount(), p.getTotalGross(), p.getTotalNet(),
                p.getProcessedAt(), p.getPublishedAt());
    }

    private SlipDto toSlipDto(SalarySlip s) {
        Employee e = s.getEmployee();
        return new SlipDto(s.getId(), s.getPayroll().getId(), e.getId(), e.getFullName(), e.getEmployeeCode(),
                e.getDesignation(), e.getDepartment() == null ? null : e.getDepartment().getName(),
                s.getPayMonth(), s.getPayYear(), period(s.getPayMonth(), s.getPayYear()), s.getDaysInMonth(),
                s.getLopDays(), s.getBasic(), s.getHra(), s.getSpecialAllowance(), s.getGross(), s.getPf(),
                s.getProfessionalTax(), s.getIncomeTax(), s.getLopDeduction(), s.getTotalDeductions(),
                s.getNetPay(), s.getGeneratedAt());
    }
}
