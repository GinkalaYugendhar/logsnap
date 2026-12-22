package com.gy.logsnap.dto;

import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record Celebration(Long employeeId, String name, String type, LocalDate date, int years) {
    }

    public record EmployeeDashboard(
            EmployeeDTO profile,
            AttendanceDtos.Today attendanceToday,
            List<LeaveDtos.Balance> leaveBalances,
            PayrollDtos.SlipDto latestPayslip,
            List<CommonDtos.HolidayDto> upcomingHolidays,
            long pendingLeaves,
            long openRequests,
            long kudosReceived,
            List<Celebration> celebrations,
            List<AnnouncementDtos.AnnouncementDto> announcements) {
    }

    public record AdminStats(
            long totalEmployees,
            long activeEmployees,
            long departments,
            long presentToday,
            long onLeaveToday,
            long pendingLeaves,
            long openRequests,
            List<CommonDtos.LabelValue> headcountByDepartment,
            List<CommonDtos.LabelValue> attendanceTrend,
            List<CommonDtos.LabelValue> payrollTrend,
            List<CommonDtos.LabelValue> leaveByType) {
    }
}
