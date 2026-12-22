package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "department", "manager"})
    Optional<Employee> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"user", "department"})
    List<Employee> findByActiveTrueOrderByFirstNameAsc();

    long countByActiveTrue();

    long countByDepartmentId(Long departmentId);

    boolean existsByEmployeeCode(String employeeCode);

    @Query("select coalesce(d.name, 'Unassigned'), count(e) from Employee e left join e.department d "
            + "where e.active = true group by d.name order by count(e) desc")
    List<Object[]> headcountByDepartment();
}
