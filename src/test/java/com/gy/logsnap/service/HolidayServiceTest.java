package com.gy.logsnap.service;

import com.gy.logsnap.entity.Holiday;
import com.gy.logsnap.repository.HolidayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HolidayServiceTest {

    @Mock
    private HolidayRepository repository;

    private HolidayService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-06T04:00:00Z"), ZoneId.of("Asia/Kolkata"));
        service = new HolidayService(repository, clock);
    }

    private static Holiday holiday(String name, String date, boolean optional) {
        return Holiday.builder().name(name).holidayDate(LocalDate.parse(date)).optional(optional).build();
    }

    @Test
    @DisplayName("identifies weekends")
    void weekends() {
        assertThat(HolidayService.isWeekend(LocalDate.parse("2026-11-07"))).isTrue();   // Saturday
        assertThat(HolidayService.isWeekend(LocalDate.parse("2026-11-08"))).isTrue();   // Sunday
        assertThat(HolidayService.isWeekend(LocalDate.parse("2026-11-09"))).isFalse();  // Monday
    }

    @Test
    @DisplayName("counts Monday to Friday and skips weekends")
    void workingDaysSkipWeekends() {
        when(repository.findByHolidayDateBetweenOrderByHolidayDate(any(), any())).thenReturn(List.of());

        assertThat(service.countWorkingDays(LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-08"))).isEqualTo(5);
        assertThat(service.countWorkingDays(LocalDate.parse("2026-11-07"), LocalDate.parse("2026-11-08"))).isZero();
    }

    @Test
    @DisplayName("excludes company holidays but not optional ones")
    void workingDaysSkipHolidays() {
        when(repository.findByHolidayDateBetweenOrderByHolidayDate(any(), any())).thenReturn(List.of(
                holiday("Company day", "2026-11-04", false),
                holiday("Optional day", "2026-11-05", true)));

        assertThat(service.countWorkingDays(LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-06"))).isEqualTo(4);
    }

    @Test
    @DisplayName("returns zero for an inverted range")
    void invertedRange() {
        assertThat(service.countWorkingDays(LocalDate.parse("2026-11-10"), LocalDate.parse("2026-11-02"))).isZero();
    }

    @Test
    @DisplayName("blocking dates only include non-optional holidays")
    void blockingDates() {
        when(repository.findByHolidayDateBetweenOrderByHolidayDate(any(), any())).thenReturn(List.of(
                holiday("A", "2026-11-04", false), holiday("B", "2026-11-05", true)));

        assertThat(service.blockingDates(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30")))
                .containsExactly(LocalDate.parse("2026-11-04"));
    }
}
