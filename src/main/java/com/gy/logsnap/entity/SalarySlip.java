package com.gy.logsnap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "salary_slips",
        uniqueConstraints = @UniqueConstraint(name = "uq_slip_employee_period", columnNames = {"employee_id", "pay_year", "pay_month"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalarySlip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_id", nullable = false)
    private Payroll payroll;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pay_month", nullable = false)
    private int payMonth;

    @Column(name = "pay_year", nullable = false)
    private int payYear;

    @Column(name = "days_in_month", nullable = false)
    private int daysInMonth;

    @Column(name = "lop_days", nullable = false, precision = 4, scale = 1)
    private BigDecimal lopDays;

    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal basic;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal hra;
    @Column(name = "special_allowance", nullable = false, precision = 14, scale = 2) private BigDecimal specialAllowance;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal gross;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal pf;
    @Column(name = "professional_tax", nullable = false, precision = 14, scale = 2) private BigDecimal professionalTax;
    @Column(name = "income_tax", nullable = false, precision = 14, scale = 2) private BigDecimal incomeTax;
    @Column(name = "lop_deduction", nullable = false, precision = 14, scale = 2) private BigDecimal lopDeduction;
    @Column(name = "total_deductions", nullable = false, precision = 14, scale = 2) private BigDecimal totalDeductions;
    @Column(name = "net_pay", nullable = false, precision = 14, scale = 2) private BigDecimal netPay;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;
}
