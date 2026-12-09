package com.dressup.security;

import com.dressup.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    @Test
    void generatesAndValidatesTokenWithEphemeralDevKey() {
        JwtService jwtService = new JwtService("", 3600000L, new MockEnvironment());
        jwtService.initKey();

        User user = new User();
        user.setId(42L);
        user.setName("Aria Vance");
        user.setEmail("aria@dressup.style");
        UserPrincipal principal = new UserPrincipal(user);

        String token = jwtService.generateToken(principal);
        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService("", 3600000L, new MockEnvironment());
        jwtService.initKey();

        assertThat(jwtService.isTokenValid("invalid.jwt.token")).isFalse();
    }
}
