package com.example.usermanagement.controller;

import com.example.usermanagement.dto.UserRequest;
import com.example.usermanagement.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    private String json(String first, String last, String email, String phone) throws Exception {
        return objectMapper.writeValueAsString(new UserRequest(first, last, email, phone));
    }

    private long createUser(String first, String last, String email) throws Exception {
        String response = mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(first, last, email, "9876543210")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void createUser_returns201WithLocationHeader() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Asha", "Kumar", "asha@example.com", "9876543210")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createUser_duplicateEmail_returns409() throws Exception {
        createUser("Asha", "Kumar", "asha@example.com");

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Another", "Person", "ASHA@example.com", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }

    @Test
    void createUser_invalidPayload_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("", "Kumar", "not-an-email", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.phone").exists());
    }

    @Test
    void createUser_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ this is not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void getUser_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/users/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found with id: 9999"));
    }

    @Test
    void getUser_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/users/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fullCrudFlow() throws Exception {
        long id = createUser("Asha", "Kumar", "asha@example.com");

        mockMvc.perform(get("/api/v1/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Asha"));

        mockMvc.perform(put("/api/v1/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Asha", "Raman", "asha@example.com", "1234567890")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Raman"))
                .andExpect(jsonPath("$.phone").value("1234567890"));

        mockMvc.perform(delete("/api/v1/users/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateUser_emailOwnedByAnotherUser_returns409() throws Exception {
        createUser("Asha", "Kumar", "asha@example.com");
        long secondId = createUser("Ravi", "Shankar", "ravi@example.com");

        mockMvc.perform(put("/api/v1/users/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Ravi", "Shankar", "asha@example.com", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void listUsers_supportsSearchAndPaging() throws Exception {
        createUser("Asha", "Kumar", "asha@example.com");
        createUser("Ravi", "Shankar", "ravi@example.com");
        createUser("Meena", "Kumar", "meena@example.com");

        mockMvc.perform(get("/api/v1/users").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/v1/users").param("search", "kumar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    void listUsers_invalidSortField_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/users").param("sortBy", "password"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedMethod_returns405InStandardFormat() throws Exception {
        mockMvc.perform(patch("/api/v1/users/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
