package com.gy.logsnap.controller;

import com.gy.logsnap.dto.CommonDtos.DirectoryEntry;
import com.gy.logsnap.dto.DashboardDtos.EmployeeDashboard;
import com.gy.logsnap.dto.EmployeeDTO;
import com.gy.logsnap.dto.ProfileUpdateRequest;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.DashboardService;
import com.gy.logsnap.service.EmployeeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employee")
@RequiredArgsConstructor
@Tag(name = "Employee self-service")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DashboardService dashboardService;

    @GetMapping("/me")
    public EmployeeDTO profile(@AuthenticationPrincipal AppUserPrincipal me) {
        return employeeService.getProfile(me.getId());
    }

    @PutMapping("/me")
    public EmployeeDTO updateProfile(@AuthenticationPrincipal AppUserPrincipal me,
                                     @Valid @RequestBody ProfileUpdateRequest request) {
        return employeeService.updateProfile(me.getId(), request);
    }

    @GetMapping("/dashboard")
    public EmployeeDashboard dashboard(@AuthenticationPrincipal AppUserPrincipal me) {
        return dashboardService.forEmployee(me.getId());
    }

    @GetMapping("/directory")
    public List<DirectoryEntry> directory() {
        return employeeService.directory();
    }
}
