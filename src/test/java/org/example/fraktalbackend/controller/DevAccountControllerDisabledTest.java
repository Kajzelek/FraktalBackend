package org.example.fraktalbackend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bez profilu dev (np. na produkcji) lista kont nie istnieje.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevAccountControllerDisabledTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void endpointDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/auth/dev-accounts"))
                .andExpect(status().isNotFound());
    }
}
