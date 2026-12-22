package com.gy.logsnap.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end API tests against the real Spring context, Flyway schema and an in-memory H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final String PASSWORD = "Passw0rdX";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    // ------------------------------------------------------------------ helpers

    private MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder b, Object body) throws Exception {
        return b.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    private JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@logsnap.test";
    }

    private JsonNode signup(String email, String role, String code) throws Exception {
        Map<String, Object> payload = new java.util.HashMap<>(Map.of(
                "firstName", "Test", "lastName", "User", "email", email, "password", PASSWORD, "role", role));
        if (code != null) {
            payload.put("adminCode", code);
        }
        return body(mvc.perform(withJson(post("/api/auth/signup"), payload)).andExpect(status().isCreated()).andReturn());
    }

    private String employeeToken() throws Exception {
        return signup(uniqueEmail(), "EMPLOYEE", null).get("accessToken").asText();
    }

    private String adminToken() throws Exception {
        return signup(uniqueEmail(), "ADMIN", "TEST-CODE").get("accessToken").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    /** A Monday at least two weeks away, in the application's time zone. */
    private static LocalDate futureMonday(int weeksAhead) {
        LocalDate monday = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusWeeks(weeksAhead).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        // keep multi-day requests inside one calendar year (a request cannot span two years)
        return monday.getDayOfYear() > 340 ? monday.plusWeeks(6) : monday;
    }

    // ------------------------------------------------------------------ authentication

    @Test
    @DisplayName("sign-up returns tokens and the employee profile")
    void signupReturnsTokens() throws Exception {
        String email = uniqueEmail();
        JsonNode res = signup(email, "EMPLOYEE", null);

        assertThat(res.get("accessToken").asText()).isNotBlank();
        assertThat(res.get("refreshToken").asText()).isNotBlank();
        assertThat(res.get("user").get("email").asText()).isEqualTo(email);
        assertThat(res.get("user").get("role").asText()).isEqualTo("EMPLOYEE");
        assertThat(res.get("user").get("employeeCode").asText()).startsWith("EMP");
    }

    @Test
    @DisplayName("duplicate sign-up is rejected with 409")
    void duplicateSignup() throws Exception {
        String email = uniqueEmail();
        signup(email, "EMPLOYEE", null);
        mvc.perform(withJson(post("/api/auth/signup"), Map.of("firstName", "A", "lastName", "B", "email", email,
                "password", PASSWORD))).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("weak passwords fail validation with field errors")
    void weakPassword() throws Exception {
        mvc.perform(withJson(post("/api/auth/signup"), Map.of("firstName", "A", "lastName", "B", "email", uniqueEmail(),
                        "password", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    @DisplayName("login succeeds with the right password and fails with a wrong one")
    void login() throws Exception {
        String email = uniqueEmail();
        signup(email, "EMPLOYEE", null);

        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", email.toUpperCase(), "password", PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").exists());
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", email, "password", "WrongPass1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("the account locks after repeated failed logins")
    void lockout() throws Exception {
        String email = uniqueEmail();
        signup(email, "EMPLOYEE", null);
        for (int i = 0; i < 5; i++) {
            mvc.perform(withJson(post("/api/auth/login"), Map.of("email", email, "password", "WrongPass1")))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("refresh tokens rotate and cannot be reused")
    void refreshRotation() throws Exception {
        JsonNode first = signup(uniqueEmail(), "EMPLOYEE", null);
        String oldRefresh = first.get("refreshToken").asText();

        MvcResult rotated = mvc.perform(withJson(post("/api/auth/refresh"), Map.of("refreshToken", oldRefresh)))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(rotated).get("refreshToken").asText()).isNotEqualTo(oldRefresh);

        mvc.perform(withJson(post("/api/auth/refresh"), Map.of("refreshToken", oldRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("logout revokes the refresh token")
    void logout() throws Exception {
        String refresh = signup(uniqueEmail(), "EMPLOYEE", null).get("refreshToken").asText();
        mvc.perform(withJson(post("/api/auth/logout"), Map.of("refreshToken", refresh))).andExpect(status().isOk());
        mvc.perform(withJson(post("/api/auth/refresh"), Map.of("refreshToken", refresh))).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ authorisation

    @Test
    @DisplayName("protected endpoints require a valid token")
    void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/employee/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/employee/me").header("Authorization", "Bearer not-a-real-token")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("the profile endpoint returns the signed-in employee")
    void profile() throws Exception {
        mvc.perform(get("/api/employee/me").header("Authorization", bearer(employeeToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("employees cannot reach admin endpoints; admins can")
    void adminAreaIsRestricted() throws Exception {
        mvc.perform(get("/api/admin/stats").header("Authorization", bearer(employeeToken()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/stats").header("Authorization", bearer(adminToken())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalEmployees").exists());
    }

    @Test
    @DisplayName("admin sign-up needs the correct access code")
    void adminSignupNeedsCode() throws Exception {
        mvc.perform(withJson(post("/api/auth/signup"), Map.of("firstName", "A", "lastName", "B", "email", uniqueEmail(),
                "password", PASSWORD, "role", "ADMIN", "adminCode", "wrong"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("health endpoint is public")
    void health() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    // ------------------------------------------------------------------ attendance

    @Test
    @DisplayName("swipe in and out, once per day")
    void attendanceFlow() throws Exception {
        String auth = bearer(employeeToken());

        mvc.perform(get("/api/attendance/today").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.checkedIn").value(false));
        mvc.perform(post("/api/attendance/check-out").header("Authorization", auth)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/attendance/check-in").header("Authorization", auth)).andExpect(status().isOk());
        mvc.perform(post("/api/attendance/check-in").header("Authorization", auth)).andExpect(status().isConflict());
        mvc.perform(post("/api/attendance/check-out").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.checkOut").exists());
        mvc.perform(post("/api/attendance/check-out").header("Authorization", auth)).andExpect(status().isConflict());
        mvc.perform(get("/api/attendance/today").header("Authorization", auth))
                .andExpect(jsonPath("$.checkedIn").value(true)).andExpect(jsonPath("$.checkedOut").value(true));
    }

    // ------------------------------------------------------------------ leave

    @Test
    @DisplayName("leave: apply, detect overlap, validate dates, approve, and track balances")
    void leaveLifecycle() throws Exception {
        String employee = bearer(employeeToken());
        String admin = bearer(adminToken());
        LocalDate monday = futureMonday(3);
        Map<String, Object> request = Map.of("leaveType", "CASUAL", "startDate", monday.toString(),
                "endDate", monday.plusDays(1).toString(), "reason", "Family function");

        MvcResult created = mvc.perform(withJson(post("/api/leaves"), request).header("Authorization", employee))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.days").value(2)).andReturn();
        long id = body(created).get("id").asLong();

        mvc.perform(withJson(post("/api/leaves"), request).header("Authorization", employee)).andExpect(status().isConflict());

        mvc.perform(withJson(post("/api/leaves"), Map.of("leaveType", "SICK", "startDate", monday.plusDays(10).toString(),
                        "endDate", monday.plusDays(9).toString(), "reason", "x")).header("Authorization", employee))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/leaves/balances")
                .param("year", String.valueOf(monday.getYear()))
                .header("Authorization", employee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.leaveType=='CASUAL')].pending").value(2))
                .andExpect(jsonPath("$[?(@.leaveType=='CASUAL')].available").value(10));

        mvc.perform(post("/api/admin/leaves/" + id + "/approve").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(post("/api/admin/leaves/" + id + "/reject").header("Authorization", admin)).andExpect(status().isConflict());

        mvc.perform(get("/api/leaves/balances")
                .param("year", String.valueOf(monday.getYear()))
                .header("Authorization", employee))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.leaveType=='CASUAL')].used").value(2))
            .andExpect(jsonPath("$[?(@.leaveType=='CASUAL')].pending").value(0))
            .andExpect(jsonPath("$[?(@.leaveType=='CASUAL')].available").value(10));
    }

    @Test
    @DisplayName("leave cannot exceed the annual quota")
    void leaveQuota() throws Exception {
        String employee = bearer(employeeToken());
        // 13 consecutive working days (Mon-Fri x ~2.6 weeks) exceed the 12-day casual quota
        LocalDate start = futureMonday(4);
        mvc.perform(withJson(post("/api/leaves"), Map.of("leaveType", "CASUAL", "startDate", start.toString(),
                        "endDate", start.plusDays(18).toString(), "reason", "Long trip")).header("Authorization", employee))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("employees see only their own leave and cannot cancel someone else's")
    void leaveIsolation() throws Exception {
        String a = bearer(employeeToken());
        String b = bearer(employeeToken());
        LocalDate monday = futureMonday(5);
        MvcResult created = mvc.perform(withJson(post("/api/leaves"), Map.of("leaveType", "EARNED", "startDate", monday.toString(),
                "endDate", monday.toString(), "reason", "Rest")).header("Authorization", a)).andExpect(status().isCreated()).andReturn();
        long id = body(created).get("id").asLong();

        mvc.perform(get("/api/leaves").header("Authorization", b)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/leaves/" + id + "/cancel").header("Authorization", b)).andExpect(status().isNotFound());
        mvc.perform(post("/api/leaves/" + id + "/cancel").header("Authorization", a))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // ------------------------------------------------------------------ employee admin + payroll

    @Test
    @DisplayName("admin can create, search and deactivate an employee")
    void employeeManagement() throws Exception {
        String admin = bearer(adminToken());
        String email = uniqueEmail();
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("firstName", "Meera");
        payload.put("lastName", "Nair");
        payload.put("email", email);
        payload.put("password", PASSWORD);
        payload.put("dateOfJoining", LocalDate.now(ZoneId.of("Asia/Kolkata")).minusMonths(2).toString());
        payload.put("annualCtc", 1200000);
        payload.put("designation", "Analyst");
        payload.put("role", "EMPLOYEE");

        MvcResult created = mvc.perform(withJson(post("/api/admin/employees"), payload).header("Authorization", admin))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value(email)).andReturn();
        long id = body(created).get("id").asLong();

        mvc.perform(get("/api/admin/employees").param("q", "meera").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.id==" + id + ")]").exists());

        mvc.perform(withJson(post("/api/admin/employees"), payload).header("Authorization", admin)).andExpect(status().isConflict());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/admin/employees/" + id)
                .header("Authorization", admin)).andExpect(status().isOk());
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isForbidden());
    }
}
