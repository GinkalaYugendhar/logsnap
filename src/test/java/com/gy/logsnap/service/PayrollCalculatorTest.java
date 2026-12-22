package com.gy.logsnap.service;

import com.gy.logsnap.service.PayrollCalculator.SalaryBreakdown;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PayrollCalculatorTest {

    private final PayrollCalculator calculator = new PayrollCalculator();

    @Test
    @DisplayName("splits a 12 LPA CTC into basic, HRA and special allowance")
    void structure() {
        SalaryBreakdown s = calculator.calculate(new BigDecimal("1200000"), BigDecimal.ZERO, 30);

        assertThat(s.gross()).isEqualByComparingTo("100000.00");
        assertThat(s.basic()).isEqualByComparingTo("50000.00");
        assertThat(s.hra()).isEqualByComparingTo("20000.00");
        assertThat(s.specialAllowance()).isEqualByComparingTo("30000.00");
        assertThat(s.basic().add(s.hra()).add(s.specialAllowance())).isEqualByComparingTo(s.gross());
    }

    @Test
    @DisplayName("caps PF at 1,800, charges professional tax and no TDS under the rebate limit")
    void deductionsWithinRebate() {
        SalaryBreakdown s = calculator.calculate(new BigDecimal("1200000"), BigDecimal.ZERO, 30);

        assertThat(s.pf()).isEqualByComparingTo("1800.00");
        assertThat(s.professionalTax()).isEqualByComparingTo("200.00");
        assertThat(s.incomeTax()).isEqualByComparingTo("0.00");
        assertThat(s.totalDeductions()).isEqualByComparingTo("2000.00");
        assertThat(s.netPay()).isEqualByComparingTo("98000.00");
    }

    @Test
    @DisplayName("deducts loss of pay pro rata to the days in the month")
    void lossOfPay() {
        SalaryBreakdown s = calculator.calculate(new BigDecimal("1200000"), new BigDecimal("3"), 30);

        assertThat(s.lopDeduction()).isEqualByComparingTo("10000.00");
        assertThat(s.netPay()).isEqualByComparingTo("88000.00");
    }

    @Test
    @DisplayName("loss of pay can never exceed the gross salary")
    void lossOfPayIsCapped() {
        SalaryBreakdown s = calculator.calculate(new BigDecimal("1200000"), new BigDecimal("45"), 30);

        assertThat(s.lopDeduction()).isEqualByComparingTo(s.gross());
        assertThat(s.netPay()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("applies new-regime slabs and 4% cess above the rebate limit")
    void slabs() {
        // 3,000,000 CTC -> taxable 2,901,000 -> 20,000 + 40,000 + 60,000 + 80,000 + 100,000 + 150,300 = 450,300 + 4% cess
        assertThat(calculator.annualIncomeTax(new BigDecimal("2901000"))).isEqualByComparingTo("468312.00");

        SalaryBreakdown s = calculator.calculate(new BigDecimal("3000000"), BigDecimal.ZERO, 30);
        assertThat(s.incomeTax()).isEqualByComparingTo("39026.00");
        assertThat(s.pf()).isEqualByComparingTo("1800.00");
    }

    @Test
    @DisplayName("no tax at or below 12 lakh taxable income (section 87A)")
    void rebate() {
        assertThat(calculator.annualIncomeTax(new BigDecimal("1200000"))).isEqualByComparingTo("0");
        assertThat(calculator.annualIncomeTax(BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("marginal relief limits tax to the income above 12 lakh")
    void marginalRelief() {
        // slab tax would be 61,500 but only 10,000 is earned above the limit -> 10,000 + 4% cess
        assertThat(calculator.annualIncomeTax(new BigDecimal("1210000"))).isEqualByComparingTo("10400.00");
    }

    @Test
    @DisplayName("is monotonic: higher income never pays less tax")
    void monotonic() {
        BigDecimal previous = BigDecimal.ZERO;
        for (long income = 0; income <= 6_000_000; income += 50_000) {
            BigDecimal tax = calculator.annualIncomeTax(BigDecimal.valueOf(income));
            assertThat(tax).isGreaterThanOrEqualTo(previous);
            previous = tax;
        }
    }
}
