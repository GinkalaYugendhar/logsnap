package com.gy.logsnap.controller;

import com.gy.logsnap.dto.AttendanceDtos.Entry;
import com.gy.logsnap.dto.AttendanceDtos.Summary;
import com.gy.logsnap.dto.AttendanceDtos.Today;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.AttendanceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
@Tag(name = "Attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final Clock clock;

    @PostMapping("/check-in")
    public Entry checkIn(@AuthenticationPrincipal AppUserPrincipal me) {
        return attendanceService.checkIn(me.getId());
    }

    @PostMapping("/check-out")
    public Entry checkOut(@AuthenticationPrincipal AppUserPrincipal me) {
        return attendanceService.checkOut(me.getId());
    }

    @GetMapping("/today")
    public Today today(@AuthenticationPrincipal AppUserPrincipal me) {
        return attendanceService.today(me.getId());
    }

    @GetMapping
    public Summary month(@AuthenticationPrincipal AppUserPrincipal me,
                         @RequestParam(required = false) Integer year,
                         @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now(clock);
        return attendanceService.month(me.getId(), year == null ? now.getYear() : year,
                month == null ? now.getMonthValue() : month);
    }
}
