package com.gy.logsnap.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure salary maths (no I/O) so it can be unit tested in isolation.
 *
 * <p>Structure: Basic = 50% of monthly gross, HRA = 40% of basic, Special allowance = remainder.
 * Employee PF = 12% of basic capped at 1,800. Professional tax = 200 for gross above 15,000.
 * Income tax (TDS) is an estimate under the new tax regime (FY 2025-26 slabs, 75,000 standard
 * deduction, section 87A rebate up to 12,00,000 with marginal relief, 4% cess).</p>
 */
@Component
public class PayrollCalculator {

    public static final BigDecimal STANDARD_DEDUCTION = BigDecimal.valueOf(75_000);

    private static final BigDecimal TWELVE = BigDecimal.valueOf(12);
    private static final BigDecimal PF_RATE = new BigDecimal("0.12");
    private static final BigDecimal PF_CAP = BigDecimal.valueOf(1_800);
    private static final BigDecimal PT_AMOUNT = BigDecimal.valueOf(200);
    private static final BigDecimal PT_THRESHOLD = BigDecimal.valueOf(15_000);
    private static final BigDecimal REBATE_LIMIT = BigDecimal.valueOf(1_200_000);
    private static final BigDecimal CESS = new BigDecimal("0.04");

    /** Upper bound of each slab and its rate. */
    private static final long[] LIMITS = {400_000, 800_000, 1_200_000, 1_600_000, 2_000_000, 2_400_000};
    private static final String[] RATES = {"0", "0.05", "0.10", "0.15", "0.20", "0.25", "0.30"};

    public record SalaryBreakdown(BigDecimal basic, BigDecimal hra, BigDecimal specialAllowance, BigDecimal gross,
                                  BigDecimal pf, BigDecimal professionalTax, BigDecimal incomeTax,
                                  BigDecimal lopDeduction, BigDecimal totalDeductions, BigDecimal netPay) {
    }

    public SalaryBreakdown calculate(BigDecimal annualCtc, BigDecimal lopDays, int daysInMonth) {
        BigDecimal gross = annualCtc.divide(TWELVE, 2, RoundingMode.HALF_UP);
        BigDecimal basic = gross.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal hra = basic.multiply(new BigDecimal("0.40")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal special = gross.subtract(basic).subtract(hra);

        BigDecimal pf = basic.multiply(PF_RATE).min(PF_CAP).setScale(2, RoundingMode.HALF_UP);
        BigDecimal pt = gross.compareTo(PT_THRESHOLD) > 0 ? PT_AMOUNT.setScale(2) : BigDecimal.ZERO.setScale(2);

        BigDecimal taxable = annualCtc.subtract(STANDARD_DEDUCTION)
                .subtract(pf.multiply(TWELVE)).subtract(pt.multiply(TWELVE)).max(BigDecimal.ZERO);
        BigDecimal tds = annualIncomeTax(taxable).divide(TWELVE, 2, RoundingMode.HALF_UP);

        BigDecimal lop = gross.multiply(lopDays).divide(BigDecimal.valueOf(daysInMonth), 2, RoundingMode.HALF_UP)
                .min(gross);
        BigDecimal deductions = pf.add(pt).add(tds).add(lop);
        BigDecimal net = gross.subtract(deductions).max(BigDecimal.ZERO);
        return new SalaryBreakdown(basic, hra, special, gross, pf, pt, tds, lop, deductions, net);
    }

    /** Annual tax under the new regime for the given taxable income, including cess. */
    public BigDecimal annualIncomeTax(BigDecimal taxableIncome) {
        if (taxableIncome.compareTo(REBATE_LIMIT) <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal lower = BigDecimal.ZERO;
        for (int i = 0; i < RATES.length; i++) {
            BigDecimal upper = i < LIMITS.length ? BigDecimal.valueOf(LIMITS[i]) : null;
            BigDecimal top = upper == null ? taxableIncome : taxableIncome.min(upper);
            if (top.compareTo(lower) > 0) {
                tax = tax.add(top.subtract(lower).multiply(new BigDecimal(RATES[i])));
            }
            if (upper == null || taxableIncome.compareTo(upper) <= 0) {
                break;
            }
            lower = upper;
        }
        // Marginal relief: tax never exceeds the income earned above the rebate limit.
        tax = tax.min(taxableIncome.subtract(REBATE_LIMIT));
        return tax.add(tax.multiply(CESS)).setScale(2, RoundingMode.HALF_UP);
    }
}
