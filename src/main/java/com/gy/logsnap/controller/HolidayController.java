package com.gy.logsnap.controller;

import com.gy.logsnap.dto.CommonDtos.HolidayDto;
import com.gy.logsnap.service.HolidayService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/holidays")
@RequiredArgsConstructor
@Tag(name = "Holidays")
public class HolidayController {

    private final HolidayService holidayService;
    private final Clock clock;

    @GetMapping
    public List<HolidayDto> list(@RequestParam(required = false) Integer year) {
        return holidayService.list(year == null ? LocalDate.now(clock).getYear() : year);
    }

    @GetMapping("/upcoming")
    public List<HolidayDto> upcoming() {
        return holidayService.upcoming();
    }
}
