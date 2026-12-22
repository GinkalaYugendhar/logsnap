package com.gy.logsnap.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Small helpers shared by the MockMvc based tests (sign-up, tokens, JSON bodies). */
public final class ApiTestSupport {

    public static final String PASSWORD = "Passw0rdX";
    public static final String ADMIN_CODE = "TEST-CODE";   // see application-test.properties

    private final MockMvc mvc;
    private final ObjectMapper json;

    public ApiTestSupport(MockMvc mvc, ObjectMapper json) {
        this.mvc = mvc;
        this.json = json;
    }

    public static String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@logsnap.test";
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    public MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder builder, Object body) throws Exception {
        return builder.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    public JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    public JsonNode signup(String firstName, String lastName, String role, String adminCode) throws Exception {
        Map<String, Object> payload = new HashMap<>(Map.of("firstName", firstName, "lastName", lastName,
                "email", uniqueEmail(), "password", PASSWORD, "role", role));
        if (adminCode != null) {
            payload.put("adminCode", adminCode);
        }
        return body(mvc.perform(withJson(post("/api/auth/signup"), payload)).andExpect(status().isCreated()).andReturn());
    }

    public String employeeToken() throws Exception {
        return signup("Test", "Employee", "EMPLOYEE", null).get("accessToken").asText();
    }

    public String adminToken() throws Exception {
        return signup("Test", "Admin", "ADMIN", ADMIN_CODE).get("accessToken").asText();
    }
}
