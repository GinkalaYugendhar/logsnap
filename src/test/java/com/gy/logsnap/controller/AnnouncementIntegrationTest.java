package com.gy.logsnap.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gy.logsnap.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static com.gy.logsnap.support.ApiTestSupport.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnnouncementIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    private ApiTestSupport api;

    @BeforeEach
    void setUp() {
        api = new ApiTestSupport(mvc, json);
    }

    private JsonNode createAs(String adminToken, String title, boolean pinned) throws Exception {
        return api.body(mvc.perform(api.withJson(post("/api/admin/announcements"), Map.of(
                        "title", title, "body", "Body of " + title, "pinned", pinned))
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isCreated()).andReturn());
    }

    @Test
    @DisplayName("only administrators may publish, edit or delete announcements")
    void writesAreAdminOnly() throws Exception {
        String employee = api.employeeToken();
        String body = json.writeValueAsString(Map.of("title", "T", "body", "B", "pinned", false));

        mvc.perform(post("/api/admin/announcements").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/announcements").contentType("application/json").content(body)
                .header("Authorization", bearer(employee))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/announcements/1").contentType("application/json").content(body)
                .header("Authorization", bearer(employee))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/announcements/1").header("Authorization", bearer(employee)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("admin publishes; the author name comes from the signed-in profile; employees can read")
    void publishAndRead() throws Exception {
        String admin = api.adminToken();
        String employee = api.employeeToken();
        String title = "Office closed " + UUID.randomUUID().toString().substring(0, 6);

        JsonNode created = createAs(admin, "  " + title + "  ", false);
        assertThat(created.get("title").asText()).isEqualTo(title);               // trimmed
        assertThat(created.get("authorName").asText()).isEqualTo("Test Admin");
        assertThat(created.get("createdAt").asText()).isNotBlank();

        JsonNode list = api.body(mvc.perform(get("/api/announcements").header("Authorization", bearer(employee)))
                .andExpect(status().isOk()).andReturn());
        assertThat(list.findValuesAsText("title")).contains(title);
    }

    @Test
    @DisplayName("pinned announcements are listed first and the dashboard shows at most three")
    void pinningAndDashboard() throws Exception {
        String admin = api.adminToken();
        String employee = api.employeeToken();
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        for (int i = 1; i <= 4; i++) {
            createAs(admin, "Regular " + i + " " + suffix, false);
        }
        JsonNode pinned = createAs(admin, "Pinned " + suffix, true);

        JsonNode list = api.body(mvc.perform(get("/api/announcements").header("Authorization", bearer(employee)))
                .andExpect(status().isOk()).andReturn());
        assertThat(list.get(0).get("id").asLong()).isEqualTo(pinned.get("id").asLong());
        assertThat(list.get(0).get("pinned").asBoolean()).isTrue();

        JsonNode dashboard = api.body(mvc.perform(get("/api/employee/dashboard").header("Authorization", bearer(employee)))
                .andExpect(status().isOk()).andReturn());
        assertThat(dashboard.get("announcements").size()).isEqualTo(3);
        assertThat(dashboard.get("announcements").get(0).get("id").asLong()).isEqualTo(pinned.get("id").asLong());
    }

    @Test
    @DisplayName("update, un-pin and delete; unknown ids answer 404; blank titles are rejected")
    void updateAndDelete() throws Exception {
        String admin = api.adminToken();
        JsonNode created = createAs(admin, "Original " + UUID.randomUUID(), true);
        long id = created.get("id").asLong();

        JsonNode updated = api.body(mvc.perform(api.withJson(put("/api/admin/announcements/" + id), Map.of(
                        "title", "Edited", "body", "New body", "pinned", false))
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andReturn());
        assertThat(updated.get("title").asText()).isEqualTo("Edited");
        assertThat(updated.get("pinned").asBoolean()).isFalse();

        mvc.perform(api.withJson(post("/api/admin/announcements"), Map.of("title", "  ", "body", "x", "pinned", false))
                .header("Authorization", bearer(admin))).andExpect(status().isBadRequest());

        mvc.perform(delete("/api/admin/announcements/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/announcements/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
        mvc.perform(api.withJson(put("/api/admin/announcements/" + id), Map.of("title", "T", "body", "B", "pinned", false))
                .header("Authorization", bearer(admin))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("unsupported HTTP methods answer 405 instead of a generic 500")
    void methodNotAllowed() throws Exception {
        String employee = api.employeeToken();
        mvc.perform(delete("/api/announcements").header("Authorization", bearer(employee)))
                .andExpect(status().isMethodNotAllowed());
    }
}
