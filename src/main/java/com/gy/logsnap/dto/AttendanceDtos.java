package com.gy.logsnap.dto;

import com.gy.logsnap.entity.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AttendanceDtos {

    private AttendanceDtos() {
    }

    public record Entry(Long id, Long employeeId, String employeeName, String employeeCode, LocalDate date,
                        LocalDateTime checkIn, LocalDateTime checkOut, AttendanceStatus status,
                        Integer workMinutes) {
    }

    public record Today(boolean checkedIn, boolean checkedOut, Entry entry, LocalDateTime serverTime) {
    }

    public record Summary(int year, int month, int present, int halfDay, int absent, int onLeave, int holidays,
                          int weekends, long totalWorkMinutes, List<Entry> entries) {
    }
}
