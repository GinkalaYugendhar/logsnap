package com.gy.logsnap.service;

import com.gy.logsnap.dto.TaxDtos.DeclarationDto;
import com.gy.logsnap.dto.TaxDtos.DeclarationRequest;
import com.gy.logsnap.dto.TaxDtos.Statement;
import com.gy.logsnap.entity.DeclarationStatus;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.SalarySlip;
import com.gy.logsnap.entity.TaxDeclaration;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.TaxDeclarationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaxService {

    static final BigDecimal SECTION_80C_LIMIT = BigDecimal.valueOf(150_000);

    private final TaxDeclarationRepository repository;
    private final EmployeeService employeeService;
    private final PayrollService payrollService;
    private final PayrollCalculator calculator;
    private final Clock clock;

    // ------------------------------------------------------------- financial year helpers

    public static String financialYearOf(LocalDate date) {
        int start = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return String.format("%d-%02d", start, (start + 1) % 100);
    }

    /** Parses "2026-27" into 2026. */
    public static int startYear(String financialYear) {
        try {
            int start = Integer.parseInt(financialYear.substring(0, 4));
            int end = Integer.parseInt(financialYear.substring(5));
            if ((start + 1) % 100 != end) {
                throw new BadRequestException("Invalid financial year: " + financialYear);
            }
            return start;
        } catch (RuntimeException ex) {
            if (ex instanceof BadRequestException) {
                throw ex;
            }
            throw new BadRequestException("Invalid financial year: " + financialYear);
        }
    }

    public String currentFinancialYear() {
        return financialYearOf(LocalDate.now(clock));
    }

    // ------------------------------------------------------------- employee declarations

    @Transactional(readOnly = true)
    public List<DeclarationDto> mine(Long userId, String financialYear) {
        Employee e = employeeService.requireByUserId(userId);
        String fy = financialYear == null ? currentFinancialYear() : financialYear;
        startYear(fy);
        return repository.findByEmployeeIdAndFinancialYearOrderByTaxSectionAscIdAsc(e.getId(), fy)
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public DeclarationDto create(Long userId, DeclarationRequest r) {
        Employee e = employeeService.requireByUserId(userId);
        startYear(r.financialYear());
        enforce80cLimit(e.getId(), r.financialYear(), r.taxSection(), r.amount(), null);
        return toDto(repository.save(TaxDeclaration.builder()
                .employee(e).financialYear(r.financialYear()).taxSection(r.taxSection())
                .description(r.description() == null ? null : r.description().trim())
                .amount(r.amount()).status(DeclarationStatus.DRAFT).build()));
    }

    @Transactional
    public DeclarationDto update(Long userId, Long id, DeclarationRequest r) {
        TaxDeclaration d = ownedDraft(userId, id);
        enforce80cLimit(d.getEmployee().getId(), r.financialYear(), r.taxSection(), r.amount(), d.getId());
        d.setFinancialYear(r.financialYear());
        d.setTaxSection(r.taxSection());
        d.setDescription(r.description() == null ? null : r.description().trim());
        d.setAmount(r.amount());
        return toDto(d);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        repository.delete(ownedDraft(userId, id));
    }

    /** Submits every draft of the financial year for verification. */
    @Transactional
    public List<DeclarationDto> submit(Long userId, String financialYear) {
        Employee e = employeeService.requireByUserId(userId);
        startYear(financialYear);
        List<TaxDeclaration> drafts = repository
                .findByEmployeeIdAndFinancialYearOrderByTaxSectionAscIdAsc(e.getId(), financialYear).stream()
                .filter(d -> d.getStatus() == DeclarationStatus.DRAFT).toList();
        if (drafts.isEmpty()) {
            throw new BadRequestException("There are no draft declarations to submit");
        }
        drafts.forEach(d -> d.setStatus(DeclarationStatus.SUBMITTED));
        return drafts.stream().map(this::toDto).toList();
    }

    @Transactional
    public DeclarationDto attachProof(Long userId, Long id, String proofReference) {
        Employee e = employeeService.requireByUserId(userId);
        TaxDeclaration d = find(id);
        if (!d.getEmployee().getId().equals(e.getId())) {
            throw new ResourceNotFoundException("Declaration not found: " + id);
        }
        if (d.getStatus() != DeclarationStatus.SUBMITTED && d.getStatus() != DeclarationStatus.REJECTED) {
            throw new BadRequestException("Proof can be attached only to submitted declarations");
        }
        d.setProofReference(proofReference.trim());
        d.setStatus(DeclarationStatus.SUBMITTED);
        return toDto(d);
    }

    // ------------------------------------------------------------- admin verification

    @Transactional(readOnly = true)
    public List<DeclarationDto> pendingVerification() {
        return repository.findByStatusOrderByCreatedAtDesc(DeclarationStatus.SUBMITTED).stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public DeclarationDto verify(Long id, boolean approved) {
        TaxDeclaration d = find(id);
        if (d.getStatus() != DeclarationStatus.SUBMITTED) {
            throw new BadRequestException("Only submitted declarations can be verified");
        }
        if (approved && (d.getProofReference() == null || d.getProofReference().isBlank())) {
            throw new BadRequestException("Proof has not been attached to this declaration");
        }
        d.setStatus(approved ? DeclarationStatus.VERIFIED : DeclarationStatus.REJECTED);
        return toDto(d);
    }

    // ------------------------------------------------------------- income tax statement

    @Transactional(readOnly = true)
    public Statement statement(Long userId, String financialYear) {
        Employee e = employeeService.requireByUserId(userId);
        String fy = financialYear == null ? currentFinancialYear() : financialYear;
        int start = startYear(fy);

        BigDecimal gross = BigDecimal.ZERO, pf = BigDecimal.ZERO, pt = BigDecimal.ZERO, tds = BigDecimal.ZERO;
        for (SalarySlip s : payrollService.slipsForFinancialYear(e.getId(), start)) {
            gross = gross.add(s.getGross());
            pf = pf.add(s.getPf());
            pt = pt.add(s.getProfessionalTax());
            tds = tds.add(s.getIncomeTax());
        }
        BigDecimal ctc = e.getAnnualCtc();
        BigDecimal monthlyPf = ctc.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("0.50")).multiply(new BigDecimal("0.12")).min(BigDecimal.valueOf(1_800));
        BigDecimal monthlyPt = ctc.compareTo(BigDecimal.valueOf(180_000)) > 0 ? BigDecimal.valueOf(200) : BigDecimal.ZERO;
        BigDecimal taxable = ctc.subtract(PayrollCalculator.STANDARD_DEDUCTION)
                .subtract(monthlyPf.multiply(BigDecimal.valueOf(12)))
                .subtract(monthlyPt.multiply(BigDecimal.valueOf(12))).max(BigDecimal.ZERO);
        BigDecimal estimated = calculator.annualIncomeTax(taxable);
        BigDecimal balance = estimated.subtract(tds).max(BigDecimal.ZERO);
        BigDecimal declared = repository.findByEmployeeIdAndFinancialYearOrderByTaxSectionAscIdAsc(e.getId(), fy)
                .stream().filter(d -> d.getStatus() != DeclarationStatus.REJECTED)
                .map(TaxDeclaration::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Statement(fy, ctc, gross, pf, pt, tds, PayrollCalculator.STANDARD_DEDUCTION, taxable, estimated,
                balance, declared, "NEW",
                List.of("Figures are an estimate based on the new tax regime and published payslips only.",
                        "Investment declarations apply only if you opt for the old regime."));
    }

    // ------------------------------------------------------------- helpers

    private void enforce80cLimit(Long employeeId, String fy, String section, BigDecimal amount, Long excludeId) {
        if (!"80C".equals(section)) {
            return;
        }
        BigDecimal existing = repository.findByEmployeeIdAndFinancialYearOrderByTaxSectionAscIdAsc(employeeId, fy)
                .stream()
                .filter(d -> "80C".equals(d.getTaxSection()) && d.getStatus() != DeclarationStatus.REJECTED)
                .filter(d -> excludeId == null || !d.getId().equals(excludeId))
                .map(TaxDeclaration::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (existing.add(amount).compareTo(SECTION_80C_LIMIT) > 0) {
            throw new BadRequestException("Section 80C declarations cannot exceed " + SECTION_80C_LIMIT.toPlainString());
        }
    }

    private TaxDeclaration ownedDraft(Long userId, Long id) {
        Employee e = employeeService.requireByUserId(userId);
        TaxDeclaration d = find(id);
        if (!d.getEmployee().getId().equals(e.getId())) {
            throw new ResourceNotFoundException("Declaration not found: " + id);
        }
        if (d.getStatus() != DeclarationStatus.DRAFT) {
            throw new BadRequestException("Only draft declarations can be changed");
        }
        return d;
    }

    private TaxDeclaration find(Long id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Declaration", id));
    }

    private DeclarationDto toDto(TaxDeclaration d) {
        return new DeclarationDto(d.getId(), d.getEmployee().getId(), d.getEmployee().getFullName(),
                d.getFinancialYear(), d.getTaxSection(), d.getDescription(), d.getAmount(), d.getStatus(),
                d.getProofReference(), d.getCreatedAt());
    }
}
