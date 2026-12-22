package com.gy.logsnap.service;

import com.gy.logsnap.dto.CommonDtos.HolidayDto;
import com.gy.logsnap.dto.CommonDtos.HolidayRequest;
import com.gy.logsnap.entity.Holiday;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.HolidayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HolidayService {

    private final HolidayRepository repository;
    private final Clock clock;

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek d = date.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
    }

    @Transactional(readOnly = true)
    public List<HolidayDto> list(int year) {
        return repository.findByHolidayDateBetweenOrderByHolidayDate(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))
                .stream().map(HolidayService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<HolidayDto> upcoming() {
        return repository.findTop5ByHolidayDateGreaterThanEqualOrderByHolidayDate(LocalDate.now(clock))
                .stream().map(HolidayService::toDto).toList();
    }

    @Transactional
    public HolidayDto create(HolidayRequest r) {
        if (repository.existsByHolidayDate(r.date())) {
            throw new ConflictException("A holiday is already defined for " + r.date());
        }
        return toDto(repository.save(Holiday.builder().name(r.name().trim()).holidayDate(r.date())
                .optional(r.optional()).build()));
    }

    @Transactional
    public void delete(Long id) {
        Holiday h = repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Holiday", id));
        repository.delete(h);
    }

    /** Dates in the range on which work is not expected (non-optional holidays). */
    @Transactional(readOnly = true)
    public Set<LocalDate> blockingDates(LocalDate from, LocalDate to) {
        Set<LocalDate> dates = new HashSet<>();
        repository.findByHolidayDateBetweenOrderByHolidayDate(from, to).stream()
                .filter(h -> !h.isOptional())
                .forEach(h -> dates.add(h.getHolidayDate()));
        return dates;
    }

    /** Working days (Mon-Fri, excluding holidays) in the inclusive range. */
    @Transactional(readOnly = true)
    public int countWorkingDays(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            return 0;
        }
        Set<LocalDate> holidays = blockingDates(from, to);
        int count = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (!isWeekend(d) && !holidays.contains(d)) {
                count++;
            }
        }
        return count;
    }

    private static HolidayDto toDto(Holiday h) {
        return new HolidayDto(h.getId(), h.getName(), h.getHolidayDate(), h.isOptional(),
                h.getHolidayDate().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
    }
}
