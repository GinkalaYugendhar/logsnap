package com.gy.logsnap.service;

import com.gy.logsnap.dto.CommonDtos.DirectoryEntry;
import com.gy.logsnap.dto.EmployeeDTO;
import com.gy.logsnap.dto.EmployeeRequest;
import com.gy.logsnap.dto.PageResponse;
import com.gy.logsnap.dto.ProfileUpdateRequest;
import com.gy.logsnap.entity.Department;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.Role;
import com.gy.logsnap.entity.User;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ConflictException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.mapper.EmployeeMapper;
import com.gy.logsnap.repository.DepartmentRepository;
import com.gy.logsnap.repository.EmployeeRepository;
import com.gy.logsnap.repository.UserRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employees;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final EmployeeMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokens;
    private final Clock clock;

    // ---------------------------------------------------------------- lookups

    @Transactional(readOnly = true)
    public Employee requireByUserId(Long userId) {
        return employees.findByUserId(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("Employee profile for user", userId));
    }

    @Transactional(readOnly = true)
    public Employee requireById(Long id) {
        return employees.findWithDetailsById(id).orElseThrow(() -> ResourceNotFoundException.of("Employee", id));
    }

    // ---------------------------------------------------------------- self service

    @Transactional(readOnly = true)
    public EmployeeDTO getProfile(Long userId) {
        return mapper.toDto(requireByUserId(userId));
    }

    @Transactional
    public EmployeeDTO updateProfile(Long userId, ProfileUpdateRequest r) {
        Employee e = requireByUserId(userId);
        if (r.phone() != null) e.setPhone(blankToNull(r.phone()));
        if (r.location() != null) e.setLocation(blankToNull(r.location()));
        if (r.gender() != null) e.setGender(blankToNull(r.gender()));
        if (r.dateOfBirth() != null) e.setDateOfBirth(r.dateOfBirth());
        return mapper.toDto(employees.save(e));
    }

    /** Lightweight list used by pickers such as the kudos recipient selector. */
    @Transactional(readOnly = true)
    public List<DirectoryEntry> directory() {
        return employees.findByActiveTrueOrderByFirstNameAsc().stream().map(mapper::toDirectoryEntry).toList();
    }

    // ---------------------------------------------------------------- creation at sign-up

    @Transactional
    public Employee createForUser(User user, String firstName, String lastName, String phone) {
        Employee e = Employee.builder()
                .user(user)
                .employeeCode(nextEmployeeCode())
                .firstName(firstName.trim())
                .lastName(lastName.trim())
                .phone(blankToNull(phone))
                .designation(user.getRole() == Role.ADMIN ? "HR Administrator" : "Employee")
                .dateOfJoining(LocalDate.now(clock))
                .build();
        return employees.save(e);
    }

    // ---------------------------------------------------------------- admin operations

    @Transactional(readOnly = true)
    public PageResponse<EmployeeDTO> search(String q, Long departmentId, Boolean active, int page, int size) {
        Specification<Employee> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                var user = root.join("user", JoinType.LEFT);
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), like),
                        cb.like(cb.lower(root.get("lastName")), like),
                        cb.like(cb.lower(cb.concat(cb.concat(root.get("firstName"), " "), root.get("lastName"))), like),
                        cb.like(cb.lower(root.get("employeeCode")), like),
                        cb.like(cb.lower(user.get("email")), like)));
            }
            if (departmentId != null) {
                ps.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (active != null) {
                ps.add(cb.equal(root.get("active"), active));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("firstName").ascending().and(Sort.by("id")));
        return PageResponse.of(employees.findAll(spec, pageable).map(mapper::toDto));
    }

    @Transactional(readOnly = true)
    public EmployeeDTO get(Long id) {
        return mapper.toDto(requireById(id));
    }

    @Transactional
    public EmployeeDTO create(EmployeeRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (r.password() == null || r.password().isBlank()) {
            throw new BadRequestException("Password is required when creating an employee");
        }
        User user = users.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(r.password()))
                .role(parseRole(r.role()))
                .enabled(r.active() == null || r.active())
                .build());
        Employee e = Employee.builder()
                .user(user)
                .employeeCode(nextEmployeeCode())
                .dateOfJoining(r.dateOfJoining())
                .build();
        apply(e, r);
        return mapper.toDto(employees.save(e));
    }

    @Transactional
    public EmployeeDTO update(Long id, EmployeeRequest r, Long actingUserId) {
        Employee e = requireById(id);
        User user = e.getUser();
        String email = r.email().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(email)) {
            if (users.existsByEmailIgnoreCase(email)) {
                throw new ConflictException("An account with this email already exists");
            }
            user.setEmail(email);
        }
        Role newRole = parseRole(r.role() == null ? user.getRole().name() : r.role());
        boolean self = user.getId().equals(actingUserId);
        if (self && newRole != user.getRole()) {
            throw new BadRequestException("You cannot change your own role");
        }
        if (self && Boolean.FALSE.equals(r.active())) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        user.setRole(newRole);
        if (r.password() != null && !r.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(r.password()));
            refreshTokens.revokeAllForUser(user.getId());
        }
        e.setDateOfJoining(r.dateOfJoining());
        apply(e, r);
        if (r.active() != null) {
            e.setActive(r.active());
            user.setEnabled(r.active());
            if (!r.active()) {
                refreshTokens.revokeAllForUser(user.getId());
            }
        }
        users.save(user);
        return mapper.toDto(employees.save(e));
    }

    @Transactional
    public void deactivate(Long id, Long actingUserId) {
        Employee e = requireById(id);
        if (e.getUser().getId().equals(actingUserId)) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        e.setActive(false);
        e.getUser().setEnabled(false);
        refreshTokens.revokeAllForUser(e.getUser().getId());
    }

    // ---------------------------------------------------------------- helpers

    private void apply(Employee e, EmployeeRequest r) {
        e.setFirstName(r.firstName().trim());
        e.setLastName(r.lastName().trim());
        e.setPhone(blankToNull(r.phone()));
        e.setDesignation(blankToNull(r.designation()));
        e.setDateOfBirth(r.dateOfBirth());
        e.setGender(blankToNull(r.gender()));
        e.setLocation(blankToNull(r.location()));
        e.setAnnualCtc(r.annualCtc());

        if (r.departmentId() == null) {
            e.setDepartment(null);
        } else {
            Department d = departments.findById(r.departmentId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Department", r.departmentId()));
            e.setDepartment(d);
        }
        if (r.managerId() == null) {
            e.setManager(null);
        } else {
            if (r.managerId().equals(e.getId())) {
                throw new BadRequestException("An employee cannot be their own manager");
            }
            e.setManager(employees.findById(r.managerId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Manager", r.managerId())));
        }
    }

    private String nextEmployeeCode() {
        long n = employees.count() + 1;
        String code;
        do {
            code = String.format("EMP%04d", n++);
        } while (employees.existsByEmployeeCode(code));
        return code;
    }

    private static Role parseRole(String role) {
        if (role == null || role.isBlank()) {
            return Role.EMPLOYEE;
        }
        try {
            return Role.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown role: " + role);
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
