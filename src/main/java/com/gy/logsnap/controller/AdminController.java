package com.gy.logsnap.controller;

import com.gy.logsnap.dto.AttendanceDtos.Entry;
import com.gy.logsnap.dto.CommonDtos.DepartmentDto;
import com.gy.logsnap.dto.CommonDtos.DepartmentRequest;
import com.gy.logsnap.dto.CommonDtos.HolidayDto;
import com.gy.logsnap.dto.CommonDtos.HolidayRequest;
import com.gy.logsnap.dto.CommonDtos.Message;
import com.gy.logsnap.dto.DashboardDtos.AdminStats;
import com.gy.logsnap.dto.EmployeeDTO;
import com.gy.logsnap.dto.EmployeeRequest;
import com.gy.logsnap.dto.LeaveDtos;
import com.gy.logsnap.dto.PageResponse;
import com.gy.logsnap.dto.PayrollDtos.PayrollDto;
import com.gy.logsnap.dto.PayrollDtos.RunRequest;
import com.gy.logsnap.dto.PayrollDtos.SlipDto;
import com.gy.logsnap.dto.RequestDtos;
import com.gy.logsnap.dto.TaxDtos.DeclarationDto;
import com.gy.logsnap.dto.TaxDtos.VerifyRequest;
import com.gy.logsnap.entity.LeaveStatus;
import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.entity.RequestType;
import com.gy.logsnap.security.model.AppUserPrincipal;
import com.gy.logsnap.service.AdminService;
import com.gy.logsnap.service.AttendanceService;
import com.gy.logsnap.service.EmployeeService;
import com.gy.logsnap.service.HolidayService;
import com.gy.logsnap.service.LeaveService;
import com.gy.logsnap.service.PayrollService;
import com.gy.logsnap.service.RequestService;
import com.gy.logsnap.service.TaxService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Everything under /api/admin requires the ADMIN role (enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Administration")
public class AdminController {

    private final AdminService adminService;
    private final EmployeeService employeeService;
    private final LeaveService leaveService;
    private final AttendanceService attendanceService;
    private final PayrollService payrollService;
    private final RequestService requestService;
    private final HolidayService holidayService;
    private final TaxService taxService;
    private final Clock clock;

    @GetMapping("/stats")
    public AdminStats stats() {
        return adminService.stats();
    }

    // ---- employees
    @GetMapping("/employees")
    public PageResponse<EmployeeDTO> employees(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Long departmentId,
                                               @RequestParam(required = false) Boolean active,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return employeeService.search(q, departmentId, active, page, size);
    }

    @GetMapping("/employees/{id}")
    public EmployeeDTO employee(@PathVariable Long id) {
        return employeeService.get(id);
    }

    @PostMapping("/employees")
    public ResponseEntity<EmployeeDTO> createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    @PutMapping("/employees/{id}")
    public EmployeeDTO updateEmployee(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id,
                                      @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request, me.getId());
    }

    @DeleteMapping("/employees/{id}")
    public Message deactivateEmployee(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        employeeService.deactivate(id, me.getId());
        return new Message("Employee deactivated");
    }

    // ---- departments
    @GetMapping("/departments")
    public List<DepartmentDto> departments() {
        return adminService.departments();
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentDto> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public DepartmentDto updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return adminService.updateDepartment(id, request);
    }

    @DeleteMapping("/departments/{id}")
    public Message deleteDepartment(@PathVariable Long id) {
        adminService.deleteDepartment(id);
        return new Message("Department deleted");
    }

    // ---- leave approvals
    @GetMapping("/leaves")
    public List<LeaveDtos.Response> leaves(@RequestParam(required = false) LeaveStatus status) {
        return leaveService.listAll(status);
    }

    @PostMapping("/leaves/{id}/approve")
    public LeaveDtos.Response approve(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id,
                                      @Valid @RequestBody(required = false) LeaveDtos.Review review) {
        return leaveService.approve(me.getId(), id, review == null ? null : review.comment());
    }

    @PostMapping("/leaves/{id}/reject")
    public LeaveDtos.Response reject(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id,
                                     @Valid @RequestBody(required = false) LeaveDtos.Review review) {
        return leaveService.reject(me.getId(), id, review == null ? null : review.comment());
    }

    // ---- attendance
    @GetMapping("/attendance")
    public List<Entry> attendance(@RequestParam(required = false)
                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceService.daily(date == null ? LocalDate.now(clock) : date);
    }

    // ---- payroll
    @GetMapping("/payroll")
    public List<PayrollDto> payrolls() {
        return payrollService.listPayrolls();
    }

    @PostMapping("/payroll/run")
    public ResponseEntity<PayrollDto> run(@Valid @RequestBody RunRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.run(request));
    }

    @GetMapping("/payroll/{id}/slips")
    public List<SlipDto> slips(@PathVariable Long id) {
        return payrollService.slipsOf(id);
    }

    @PostMapping("/payroll/{id}/publish")
    public PayrollDto publish(@PathVariable Long id) {
        return payrollService.publish(id);
    }

    @DeleteMapping("/payroll/{id}")
    public Message deletePayroll(@PathVariable Long id) {
        payrollService.delete(id);
        return new Message("Payroll deleted");
    }

    // ---- requests
    @GetMapping("/requests")
    public List<RequestDtos.Response> requests(@RequestParam(required = false) RequestStatus status,
                                               @RequestParam(required = false) RequestType type) {
        return requestService.listAll(status, type);
    }

    @PutMapping("/requests/{id}")
    public RequestDtos.Response updateRequest(@PathVariable Long id, @Valid @RequestBody RequestDtos.Update update) {
        return requestService.update(id, update);
    }

    // ---- holidays
    @PostMapping("/holidays")
    public ResponseEntity<HolidayDto> createHoliday(@Valid @RequestBody HolidayRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(holidayService.create(request));
    }

    @DeleteMapping("/holidays/{id}")
    public Message deleteHoliday(@PathVariable Long id) {
        holidayService.delete(id);
        return new Message("Holiday deleted");
    }

    // ---- tax proof verification
    @GetMapping("/tax/declarations")
    public List<DeclarationDto> pendingDeclarations() {
        return taxService.pendingVerification();
    }

    @PostMapping("/tax/declarations/{id}/verify")
    public DeclarationDto verify(@PathVariable Long id, @RequestBody VerifyRequest request) {
        return taxService.verify(id, request.approved());
    }
}
