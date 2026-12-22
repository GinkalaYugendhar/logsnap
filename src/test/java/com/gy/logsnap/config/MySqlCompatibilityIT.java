package com.gy.logsnap.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gy.logsnap.support.ApiTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static com.gy.logsnap.support.ApiTestSupport.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the application against a REAL MySQL 8 database - the one thing the H2 based tests cannot prove.
 * It is skipped unless MYSQL_TEST_URL is set, so a normal {@code mvn verify} stays self-contained. CI runs it
 * against a MySQL service container:
 * <pre>
 *   MYSQL_TEST_URL='jdbc:mysql://localhost:3306/logsnap_test?connectionTimeZone=UTC' \
 *   MYSQL_TEST_USER=root MYSQL_TEST_PASSWORD=secret  ./mvnw test -Dtest=MySqlCompatibilityIT
 * </pre>
 * The database must be empty: Flyway builds the schema, then Hibernate VALIDATES every entity against it
 * (column types, enums, timestamps) before any request is served.
 */
@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_TEST_URL}",
        "spring.datasource.username=${MYSQL_TEST_USER:root}",
        "spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MySqlCompatibilityIT {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private Map<String, JpaRepository<?, ?>> repositories;

    @Test
    @DisplayName("Flyway + Hibernate schema validation pass on MySQL and every table is readable")
    void schemaIsValidAndReadable() {
        // reaching this line means the context started: migrations applied and ddl-auto=validate accepted the mapping
        repositories.values().forEach(r -> r.findAll(PageRequest.of(0, 1)));
    }

    @Test
    @DisplayName("sign-up, announcements and dashboard round-trip through MySQL (enums, timestamps, booleans)")
    void writesAndReadsBack() throws Exception {
        ApiTestSupport api = new ApiTestSupport(mvc, json);
        String admin = api.adminToken();
        String employee = api.employeeToken();

        mvc.perform(api.withJson(post("/api/admin/announcements"), Map.of("title", "MySQL smoke", "body", "ok", "pinned", true))
                .header("Authorization", bearer(admin))).andExpect(status().isCreated());

        JsonNode dashboard = api.body(mvc.perform(get("/api/employee/dashboard").header("Authorization", bearer(employee)))
                .andExpect(status().isOk()).andReturn());
        assertThat(dashboard.get("announcements").get(0).get("title").asText()).isEqualTo("MySQL smoke");
        assertThat(dashboard.get("profile").get("employeeCode").asText()).startsWith("EMP");

        // timestamps are stored as UTC: the ISO instant must end with Z and be close to "now"
        String createdAt = dashboard.get("announcements").get(0).get("createdAt").asText();
        assertThat(java.time.Instant.parse(createdAt)).isBetween(
                java.time.Instant.now().minusSeconds(120), java.time.Instant.now().plusSeconds(5));
    }
}
