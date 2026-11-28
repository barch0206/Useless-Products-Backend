package com.products.productservice.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.products.productservice.model.AuthResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.auth.jwt-secret=test-only-auth-secret-must-be-at-least-32-bytes")
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginRefreshMeAndLogoutFlow() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String password = "a-long-password";

        MvcResult registerResult = mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", email, "password", password, "displayName", "Test User"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn();
        AuthResponse registered = objectMapper.readValue(
                registerResult.getResponse().getContentAsString(), AuthResponse.class);

        mockMvc.perform(get("/me")
                        .header("Authorization", "Bearer " + registered.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(registered.user().id().toString()));

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse loggedIn = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(), AuthResponse.class);

        MvcResult refreshResult = mockMvc.perform(post("/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", loggedIn.refreshToken()))))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse refreshed = objectMapper.readValue(
                refreshResult.getResponse().getContentAsString(), AuthResponse.class);

        org.assertj.core.api.Assertions.assertThat(refreshed.refreshToken()).isNotEqualTo(loggedIn.refreshToken());
        mockMvc.perform(post("/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", loggedIn.refreshToken()))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshed.refreshToken()))))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshed.refreshToken()))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meRequiresAnAccessToken() throws Exception {
        mockMvc.perform(get("/me")).andExpect(status().isUnauthorized());
    }
}
