package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface SalarySlipRepository extends JpaRepository<SalarySlip, Long> {

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "payroll"})
    Optional<SalarySlip> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"employee", "payroll"})
    List<SalarySlip> findByPayrollIdOrderByEmployeeFirstNameAsc(Long payrollId);

    @EntityGraph(attributePaths = {"employee", "payroll"})
    List<SalarySlip> findByEmployeeIdAndPayrollStatusOrderByPayYearDescPayMonthDesc(Long employeeId, Payroll.Status status);

    @Modifying
    @Query("delete from SalarySlip s where s.payroll.id = :payrollId")
    void deleteByPayrollId(@Param("payrollId") Long payrollId);
}
