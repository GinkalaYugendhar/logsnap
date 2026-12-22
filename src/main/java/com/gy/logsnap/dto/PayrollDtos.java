package com.gy.logsnap.dto;

import com.gy.logsnap.entity.Payroll;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class PayrollDtos {

    private PayrollDtos() {
    }

    public record RunRequest(@Min(1) @Max(12) int month, @Min(2000) @Max(2100) int year) {
    }

    public record PayrollDto(Long id, int month, int year, String period, Payroll.Status status, int employeeCount,
                             BigDecimal totalGross, BigDecimal totalNet, Instant processedAt, Instant publishedAt) {
    }

    public record SlipDto(Long id, Long payrollId, Long employeeId, String employeeName, String employeeCode,
                          String designation, String department, int month, int year, String period,
                          int daysInMonth, BigDecimal lopDays, BigDecimal basic, BigDecimal hra,
                          BigDecimal specialAllowance, BigDecimal gross, BigDecimal pf, BigDecimal professionalTax,
                          BigDecimal incomeTax, BigDecimal lopDeduction, BigDecimal totalDeductions,
                          BigDecimal netPay, Instant generatedAt) {
    }

    public record MonthRow(int month, int year, String period, BigDecimal gross, BigDecimal deductions,
                           BigDecimal incomeTax, BigDecimal netPay) {
    }

    /** Year-to-date (financial year) salary report. */
    public record YtdReport(String financialYear, List<MonthRow> months, BigDecimal totalGross,
                            BigDecimal totalDeductions, BigDecimal totalIncomeTax, BigDecimal totalNet) {
    }
}
