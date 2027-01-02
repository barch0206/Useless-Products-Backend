package com.products.productservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.products.productservice.model.AuthResponse;
import com.products.productservice.model.UserResponse;
import com.products.productservice.service.AuthService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

        @Mock
        private AuthService authService;

        private AuthController authController;
        private MockMvc mockMvc;
        private AuthResponse authResponse;

        @BeforeEach
        void setUp() {
                authController = new AuthController(authService);
                mockMvc = MockMvcBuilders.standaloneSetup(authController)
                                .addPlaceholderValue("app.allowed.origins", "http://localhost:3000")
                                .build();
                authResponse = new AuthResponse(
                                "access-token",
                                "refresh-token",
                                "Bearer",
                                900,
                                new UserResponse(
                                                UUID.randomUUID(),
                                                "person@example.com",
                                                "Person",
                                                null,
                                                Instant.parse("2026-01-02T03:04:05Z"),
                                                "user"));
        }

        @Test
        void registerAndLoginRoutesReturnAuthResponses() throws Exception {
                when(authService.register(any())).thenReturn(authResponse);
                when(authService.login(any())).thenReturn(authResponse);

                mockMvc.perform(post("/register")
                                .contentType("application/json")
                                .content("""
                                                {"email":"person@example.com","password":"a-long-password","displayName":"Person"}
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.accessToken").value("access-token"))
                                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

                mockMvc.perform(post("/login")
                                .contentType("application/json")
                                .content("""
                                                {"email":"person@example.com","password":"a-long-password"}
                                                """))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.refreshToken").value("refresh-token"));
        }

        @Test
        void refreshAndLogoutRoutesDelegateToAuthService() throws Exception {
                when(authService.refresh("refresh-token")).thenReturn(authResponse);

                mockMvc.perform(post("/refresh")
                                .contentType("application/json")
                                .content("{\"refreshToken\":\"refresh-token\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.accessToken").value("access-token"));

                mockMvc.perform(post("/logout")
                                .contentType("application/json")
                                .content("{\"refreshToken\":\"refresh-token\"}"))
                                .andExpect(status().isNoContent());

                verify(authService).refresh("refresh-token");
                verify(authService).logout("refresh-token");
        }

        @Test
        void meUsesAuthenticatedSubject() {
                UUID userId = UUID.randomUUID();
                Jwt jwt = Jwt.withTokenValue("token")
                                .header("alg", "HS256")
                                .subject(userId.toString())
                                .issuedAt(Instant.now())
                                .expiresAt(Instant.now().plusSeconds(60))
                                .build();
                UserResponse user = new UserResponse(userId, "person@example.com", "Person", null, Instant.now(),
                                "user");
                when(authService.getCurrentUser(userId)).thenReturn(user);

                org.assertj.core.api.Assertions.assertThat(authController.me(jwt)).isEqualTo(user);

                verify(authService).getCurrentUser(userId);
        }
}
