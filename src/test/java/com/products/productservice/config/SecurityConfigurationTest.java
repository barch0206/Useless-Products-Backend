package com.products.productservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class SecurityConfigurationTest {

    private final SecurityConfiguration securityConfiguration = new SecurityConfiguration();

    @Test
    void jwtRolesBecomeSpringSecurityRoleAuthorities() {
        Jwt adminJwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("roles", List.of("ADMIN"))
                .build();
        Jwt userJwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .claim("roles", List.of("USER"))
                .build();

        var admin = securityConfiguration.jwtAuthenticationConverter().convert(adminJwt);
        var user = securityConfiguration.jwtAuthenticationConverter().convert(userJwt);

        assertThat(admin.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
    }
}
