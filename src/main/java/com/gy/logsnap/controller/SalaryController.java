package com.gy.logsnap.controller;

import com.gy.logsnap.dto.PayrollDtos.SlipDto;
import com.gy.logsnap.dto.PayrollDtos.YtdReport;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.PayrollService;
import com.gy.logsnap.service.TaxService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/salary")
@RequiredArgsConstructor
@Tag(name = "Salary")
public class SalaryController {

    private final PayrollService payrollService;
    private final TaxService taxService;

    @GetMapping("/payslips")
    public List<SlipDto> payslips(@AuthenticationPrincipal AppUserPrincipal me) {
        return payrollService.mySlips(me.getId());
    }

    @GetMapping("/payslips/{id}")
    public SlipDto payslip(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        return payrollService.getSlip(me.getId(), me.isAdmin(), id);
    }

    @GetMapping("/ytd")
    public YtdReport ytd(@AuthenticationPrincipal AppUserPrincipal me,
                         @RequestParam(required = false) String fy) {
        return payrollService.ytd(me.getId(), fy == null ? taxService.currentFinancialYear() : fy);
    }
}
