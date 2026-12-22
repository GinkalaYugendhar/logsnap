package com.gy.logsnap.mapper;

import com.gy.logsnap.dto.CommonDtos.DirectoryEntry;
import com.gy.logsnap.dto.EmployeeDTO;
import com.gy.logsnap.entity.Department;
import com.gy.logsnap.entity.Employee;
import org.springframework.stereotype.Component;

/**
 * Maps entities to DTOs. Must be called inside a transaction (lazy associations).
 */
@Component
public class EmployeeMapper {

    public EmployeeDTO toDto(Employee e) {
        Department d = e.getDepartment();
        Employee m = e.getManager();
        return new EmployeeDTO(
                e.getId(),
                e.getEmployeeCode(),
                e.getFirstName(),
                e.getLastName(),
                e.getUser().getEmail(),
                e.getUser().getRole().name(),
                e.getPhone(),
                e.getDesignation(),
                d == null ? null : d.getId(),
                d == null ? null : d.getName(),
                m == null ? null : m.getId(),
                m == null ? null : m.getFullName(),
                e.getDateOfJoining(),
                e.getDateOfBirth(),
                e.getGender(),
                e.getLocation(),
                e.getAnnualCtc(),
                e.isActive());
    }

    public DirectoryEntry toDirectoryEntry(Employee e) {
        Department d = e.getDepartment();
        return new DirectoryEntry(e.getId(), e.getFullName(), e.getEmployeeCode(), e.getDesignation(),
                d == null ? null : d.getName());
    }
}
