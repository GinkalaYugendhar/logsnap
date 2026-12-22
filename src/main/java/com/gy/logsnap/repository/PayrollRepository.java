package com.gy.logsnap.repository;

import com.gy.logsnap.entity.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    Optional<Payroll> findByPayYearAndPayMonth(int payYear, int payMonth);

    List<Payroll> findAllByOrderByPayYearDescPayMonthDesc();

    List<Payroll> findTop6ByOrderByPayYearDescPayMonthDesc();
}
