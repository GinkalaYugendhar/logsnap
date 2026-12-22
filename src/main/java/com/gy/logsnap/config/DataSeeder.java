package com.gy.logsnap.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gy.logsnap.dto.PayrollDtos.PayrollDto;
import com.gy.logsnap.dto.PayrollDtos.RunRequest;
import com.gy.logsnap.entity.*;
import com.gy.logsnap.repository.*;
import com.gy.logsnap.service.HolidayService;
import com.gy.logsnap.service.PayrollService;
import com.gy.logsnap.service.TaxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Populates an empty database with realistic sample data (development) and optionally bootstraps the
 * first administrator (production). Seeding runs only when {@code app.seed.enabled=true} and no users exist.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String EMPLOYEE_PASSWORD = "Employee@123";

    private final AppProperties props;
    private final PasswordEncoder encoder;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final UserRepository users;
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final HolidayRepository holidays;
    private final AttendanceRepository attendance;
    private final LeaveRequestRepository leaves;
    private final ServiceRequestRepository requests;
    private final KudosRepository kudos;
    private final PostRepository posts;
    private final AnnouncementRepository announcements;
    private final TaxDeclarationRepository declarations;
    private final HolidayService holidayService;
    private final PayrollService payrollService;

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SeedData(List<Dept> departments, List<Hol> holidays, List<Emp> employees, List<PostSeed> posts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Dept(String name, String description) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Hol(String name, LocalDate date, boolean optional) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Emp(String firstName, String lastName, String role, String designation, String department,
               BigDecimal annualCtc, String gender, LocalDate dateOfBirth, LocalDate dateOfJoining,
               String location, String phone, String manager) {
        String fullName() {
            return firstName + " " + lastName;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PostSeed(String author, String content) {
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        bootstrapAdmin();
        if (!props.seed().enabled() || users.count() > 0) {
            return;
        }
        log.info("Seeding sample data...");
        try (InputStream in = new ClassPathResource("data/dummy-data.json").getInputStream()) {
            seed(objectMapper.readValue(in, SeedData.class));
        }
        log.info("Sample data ready. Admin: admin email below / {} - Employees use {}", ADMIN_PASSWORD, EMPLOYEE_PASSWORD);
    }

    // ------------------------------------------------------------- production bootstrap

    private void bootstrapAdmin() {
        String email = props.admin() == null ? null : props.admin().bootstrapEmail();
        String password = props.admin() == null ? null : props.admin().bootstrapPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()
                || users.existsByRole(Role.ADMIN)) {
            return;
        }
        User user = users.save(User.builder().email(email.trim().toLowerCase())
                .passwordHash(encoder.encode(password)).role(Role.ADMIN).build());
        employees.save(Employee.builder().user(user).employeeCode("EMP0001").firstName("System")
                .lastName("Administrator").designation("HR Administrator")
                .dateOfJoining(LocalDate.now(clock)).build());
        log.info("Bootstrapped initial administrator {}", email);
    }

    // ------------------------------------------------------------- sample data

    private void seed(SeedData data) {
        LocalDate today = LocalDate.now(clock);
        Random rnd = new Random(42);

        Map<String, Department> depts = new HashMap<>();
        data.departments().forEach(d ->
                depts.put(d.name(), departments.save(Department.builder().name(d.name()).description(d.description()).build())));
        data.holidays().forEach(h ->
                holidays.save(Holiday.builder().name(h.name()).holidayDate(h.date()).optional(h.optional()).build()));

        String adminHash = encoder.encode(ADMIN_PASSWORD);
        String employeeHash = encoder.encode(EMPLOYEE_PASSWORD);
        Map<String, Employee> byName = new HashMap<>();
        List<Employee> all = new ArrayList<>();
        int index = 1;
        for (Emp e : data.employees()) {
            Role role = Role.valueOf(e.role());
            String email = role == Role.ADMIN
                    ? "admin@logsnap.com"
                    : (e.firstName() + "." + e.lastName()).toLowerCase() + "@logsnap.com";
            User user = users.save(User.builder().email(email)
                    .passwordHash(role == Role.ADMIN ? adminHash : employeeHash).role(role).build());
            Employee emp = employees.save(Employee.builder().user(user)
                    .employeeCode(String.format("EMP%04d", index++))
                    .firstName(e.firstName()).lastName(e.lastName()).phone(e.phone())
                    .designation(e.designation()).department(depts.get(e.department()))
                    .manager(e.manager() == null ? null : byName.get(e.manager()))
                    .dateOfJoining(e.dateOfJoining()).dateOfBirth(e.dateOfBirth())
                    .gender(e.gender()).location(e.location()).annualCtc(e.annualCtc()).build());
            byName.put(e.fullName(), emp);
            all.add(emp);
        }
        Employee admin = all.stream().filter(e -> e.getUser().getRole() == Role.ADMIN).findFirst().orElseThrow();

        Map<Long, Set<LocalDate>> approvedLeaveDates = seedLeaves(all, admin, today, rnd);
        seedAttendance(all, approvedLeaveDates, today, rnd);
        seedPayroll();
        seedRequests(byName, admin);
        seedSocial(data, byName, rnd);
        seedAnnouncements();
        seedTax(byName, today);
    }

    private Map<Long, Set<LocalDate>> seedLeaves(List<Employee> all, Employee admin, LocalDate today, Random rnd) {
        Map<Long, Set<LocalDate>> used = new HashMap<>();
        Map<Long, Set<LocalDate>> approved = new HashMap<>();
        for (Employee e : all) {
            used.put(e.getId(), new HashSet<>());
            approved.put(e.getId(), new HashSet<>());
            Employee reviewer = e.getId().equals(admin.getId()) ? all.get(1) : admin;
            LocalDate earliest = e.getDateOfJoining().isAfter(today.minusDays(100)) ? e.getDateOfJoining().plusDays(7)
                    : today.minusDays(100);

            for (int i = 0; i < 2; i++) {
                LocalDate start = today.minusDays(5 + rnd.nextInt(90));
                if (start.isBefore(earliest)) {
                    continue;
                }
                LocalDate end = start.plusDays(rnd.nextInt(2));
                saveLeave(e, i == 0 ? LeaveType.CASUAL : LeaveType.SICK, start, end, LeaveStatus.APPROVED, reviewer,
                        used.get(e.getId()), approved.get(e.getId()), "Personal work", "Approved");
            }
            if (rnd.nextInt(100) < 35) {
                LocalDate start = today.plusDays(7 + rnd.nextInt(20));
                saveLeave(e, LeaveType.CASUAL, start, start.plusDays(rnd.nextInt(3)), LeaveStatus.PENDING, null,
                        used.get(e.getId()), approved.get(e.getId()), "Family function", null);
            }
        }
        // One rejected request to make the history list realistic.
        Employee priya = all.get(2);
        LocalDate start = today.plusDays(35);
        saveLeave(priya, LeaveType.EARNED, start, start.plusDays(4), LeaveStatus.REJECTED, admin,
                used.get(priya.getId()), approved.get(priya.getId()), "Vacation", "Release freeze - please reschedule");
        return approved;
    }

    private void saveLeave(Employee e, LeaveType type, LocalDate start, LocalDate end, LeaveStatus status,
                           Employee reviewer, Set<LocalDate> used, Set<LocalDate> approved, String reason, String comment) {
        int days = holidayService.countWorkingDays(start, end);
        if (days == 0) {
            return;
        }
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (used.contains(d)) {
                return;
            }
        }
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            used.add(d);
            if (status == LeaveStatus.APPROVED) {
                approved.add(d);
            }
        }
        LeaveRequest l = LeaveRequest.builder().employee(e).leaveType(type).startDate(start).endDate(end)
                .days(days).reason(reason).status(status).reviewedBy(reviewer).reviewComment(comment).build();
        if (reviewer != null) {
            l.setReviewedAt(java.time.Instant.now(clock));
        }
        leaves.save(l);
    }

    private void seedAttendance(List<Employee> all, Map<Long, Set<LocalDate>> leaveDates, LocalDate today, Random rnd) {
        LocalDate from = today.minusDays(110);
        Set<LocalDate> blocked = holidayService.blockingDates(from, today);
        List<Attendance> batch = new ArrayList<>();
        for (Employee e : all) {
            LocalDate start = e.getDateOfJoining().isAfter(from) ? e.getDateOfJoining() : from;
            for (LocalDate d = start; d.isBefore(today); d = d.plusDays(1)) {
                if (HolidayService.isWeekend(d) || blocked.contains(d) || leaveDates.get(e.getId()).contains(d)) {
                    continue;
                }
                int roll = rnd.nextInt(100);
                if (roll >= 97) {
                    continue; // absent
                }
                boolean half = roll >= 93;
                LocalDateTime in = LocalDateTime.of(d, LocalTime.of(9, 0)).plusMinutes(rnd.nextInt(90) - 30);
                int minutes = half ? 200 + rnd.nextInt(35) : 480 + rnd.nextInt(120) - 30;
                batch.add(Attendance.builder().employee(e).workDate(d).checkIn(in).checkOut(in.plusMinutes(minutes))
                        .workMinutes(minutes).status(half ? AttendanceStatus.HALF_DAY : AttendanceStatus.PRESENT).build());
            }
        }
        attendance.saveAll(batch);
    }

    private void seedPayroll() {
        YearMonth now = YearMonth.now(clock);
        for (int i = 3; i >= 1; i--) {
            YearMonth ym = now.minusMonths(i);
            try {
                PayrollDto p = payrollService.run(new RunRequest(ym.getMonthValue(), ym.getYear()));
                payrollService.publish(p.id());
            } catch (RuntimeException ex) {
                log.warn("Skipping sample payroll for {}: {}", ym, ex.getMessage());
            }
        }
    }

    private void seedRequests(Map<String, Employee> byName, Employee admin) {
        Employee priya = byName.get("Priya Sharma");
        Employee rohan = byName.get("Rohan Gupta");
        Employee sneha = byName.get("Sneha Iyer");
        requests.save(ServiceRequest.builder().employee(priya).requestType(RequestType.HELPDESK).category("IT")
                .subject("Laptop battery drains quickly").description("Battery lasts under two hours after the last update.")
                .status(RequestStatus.IN_PROGRESS).response("A replacement battery has been ordered.").build());
        requests.save(ServiceRequest.builder().employee(rohan).requestType(RequestType.REIMBURSEMENT)
                .category("Travel").subject("Client visit cab fare").description("Cab receipts for the client visit.")
                .amount(new BigDecimal("2450.00")).status(RequestStatus.OPEN).build());
        requests.save(ServiceRequest.builder().employee(sneha).requestType(RequestType.REIMBURSEMENT)
                .category("Internet").subject("Broadband bill - October").amount(new BigDecimal("999.00"))
                .status(RequestStatus.APPROVED).response("Approved. Will be paid with next payroll.").build());
        requests.save(ServiceRequest.builder().employee(rohan).requestType(RequestType.DOCUMENT)
                .category("Employment letter").subject("Employment verification letter")
                .description("Needed for a bank loan application.").status(RequestStatus.OPEN).build());
    }

    private void seedSocial(SeedData data, Map<String, Employee> byName, Random rnd) {
        List<Employee> everyone = new ArrayList<>(byName.values());
        for (PostSeed p : data.posts()) {
            Employee author = byName.get(p.author());
            if (author == null) {
                continue;
            }
            Post post = Post.builder().author(author).content(p.content()).build();
            everyone.stream().filter(e -> rnd.nextInt(100) < 40).forEach(e -> post.getLikedBy().add(e.getId()));
            posts.save(post);
        }
        kudos.save(Kudos.builder().fromEmployee(byName.get("Arjun Mehta")).toEmployee(byName.get("Priya Sharma"))
                .badge("Team Player").message("Thanks for mentoring the new joiners this quarter!").build());
        kudos.save(Kudos.builder().fromEmployee(byName.get("Priya Sharma")).toEmployee(byName.get("Sneha Iyer"))
                .badge("Quality Champion").message("Your regression suite caught a critical bug before release.").build());
        kudos.save(Kudos.builder().fromEmployee(byName.get("Ananya Rao")).toEmployee(byName.get("Tanvi Bhatt"))
                .badge("Rising Star").message("Smooth onboarding experience for the October batch. Well done!").build());
    }

    private void seedAnnouncements() {
        announcements.save(Announcement.builder().title("Welcome to the new LogSnap portal")
                .body("Mark your attendance, apply for leave, download payslips and declare tax investments from one place. "
                        + "Reach out to HR if anything looks off.")
                .authorName("HR Team").pinned(true).build());
        announcements.save(Announcement.builder().title("Annual health check-up camp")
                .body("Free health check-ups for all employees next Friday in the cafeteria, 10:00-16:00. "
                        + "Register with HR before Wednesday.")
                .authorName("HR Team").build());
        announcements.save(Announcement.builder().title("Investment proof submission")
                .body("Please submit your tax declarations and proofs under Tax declarations before the month end "
                        + "so they can be reflected in payroll.")
                .authorName("Finance").build());
    }

    private void seedTax(Map<String, Employee> byName, LocalDate today) {
        String fy = TaxService.financialYearOf(today);
        Employee priya = byName.get("Priya Sharma");
        Employee rohan = byName.get("Rohan Gupta");
        declarations.save(TaxDeclaration.builder().employee(priya).financialYear(fy).taxSection("80C")
                .description("PPF and ELSS").amount(new BigDecimal("150000")).status(DeclarationStatus.SUBMITTED)
                .proofReference("PPF-2026-884412").build());
        declarations.save(TaxDeclaration.builder().employee(priya).financialYear(fy).taxSection("80D")
                .description("Health insurance premium").amount(new BigDecimal("25000")).status(DeclarationStatus.DRAFT).build());
        declarations.save(TaxDeclaration.builder().employee(rohan).financialYear(fy).taxSection("80C")
                .description("ELSS mutual fund").amount(new BigDecimal("50000")).status(DeclarationStatus.DRAFT).build());
    }
}
