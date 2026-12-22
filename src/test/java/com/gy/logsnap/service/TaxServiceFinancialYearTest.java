package com.gy.logsnap.service;

import com.gy.logsnap.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaxServiceFinancialYearTest {

    @Test
    void financialYearStartsInApril() {
        assertThat(TaxService.financialYearOf(LocalDate.parse("2026-04-01"))).isEqualTo("2026-27");
        assertThat(TaxService.financialYearOf(LocalDate.parse("2026-11-06"))).isEqualTo("2026-27");
        assertThat(TaxService.financialYearOf(LocalDate.parse("2027-03-31"))).isEqualTo("2026-27");
        assertThat(TaxService.financialYearOf(LocalDate.parse("2026-03-31"))).isEqualTo("2025-26");
    }

    @Test
    void parsesTheStartYear() {
        assertThat(TaxService.startYear("2026-27")).isEqualTo(2026);
        assertThat(TaxService.startYear("2099-00")).isEqualTo(2099);
    }

    @Test
    void rejectsInconsistentYears() {
        assertThatThrownBy(() -> TaxService.startYear("2026-29")).isInstanceOf(BadRequestException.class);
    }
}
