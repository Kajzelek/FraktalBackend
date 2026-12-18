package org.example.fraktalbackend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * W profilu dev lista kont do szybkiego logowania jest dostępna, a hasła z niej działają.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "dev"})
class DevAccountControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsSeededAccountsAndTheirPasswordsWork() throws Exception {
        mockMvc.perform(get("/api/auth/dev-accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("admin@fraktal.pl")))
                .andExpect(jsonPath("$[*].email", hasItem("student@fraktal.pl")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@fraktal.pl\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
