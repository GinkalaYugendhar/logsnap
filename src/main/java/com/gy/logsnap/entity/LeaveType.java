package com.gy.logsnap.entity;

public enum LeaveType {
    CASUAL(12),
    SICK(12),
    EARNED(15),
    /** Unpaid leave has no quota; it is deducted as loss of pay during payroll. */
    UNPAID(null);

    private final Integer annualQuota;

    LeaveType(Integer annualQuota) {
        this.annualQuota = annualQuota;
    }

    /** @return working days per calendar year, or {@code null} when unlimited. */
    public Integer getAnnualQuota() {
        return annualQuota;
    }
}
