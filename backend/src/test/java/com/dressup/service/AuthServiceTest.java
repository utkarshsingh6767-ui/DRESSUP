package com.dressup.service;

import com.dressup.dto.AuthResponse;
import com.dressup.dto.LoginRequest;
import com.dressup.dto.SignupRequest;
import com.dressup.entity.User;
import com.dressup.entity.UserPreferences;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.UnauthorizedException;
import com.dressup.repository.UserPreferencesRepository;
import com.dressup.repository.UserRepository;
import com.dressup.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserPreferencesRepository preferencesRepository;
    @Mock
    private HttpClient httpClient;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        JwtService jwtService = new JwtService("", 86400000L, new MockEnvironment());
        jwtService.initKey();
        ObjectMapper objectMapper = new ObjectMapper();
        DtoMapper dtoMapper = new DtoMapper(new JsonListCodec(objectMapper));
        authService = new AuthService(
                userRepository,
                preferencesRepository,
                passwordEncoder,
                jwtService,
                dtoMapper,
                httpClient,
                objectMapper,
                "",
                86400000L
        );
    }

    @Test
    void signupHashesPasswordAndReturnsJwt() {
        when(userRepository.existsByEmailIgnoreCase("maya@dressup.app")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(preferencesRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(preferencesRepository.save(any(UserPreferences.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.signup(new SignupRequest("Maya Lin", "Maya@dressup.app", "SecretPass123"));

        assertThat(response.token()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("maya@dressup.app");
        assertThat(response.user().name()).isEqualTo("Maya Lin");
    }

    @Test
    void signupRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("maya@dressup.app")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(new SignupRequest("Maya", "maya@dressup.app", "SecretPass123")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void loginRejectsWrongPassword() {
        User existing = new User();
        existing.setId(5L);
        existing.setName("Maya");
        existing.setEmail("maya@dressup.app");
        existing.setPasswordHash(passwordEncoder.encode("CorrectPass123"));

        when(userRepository.findByEmailIgnoreCase("maya@dressup.app")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.login(new LoginRequest("maya@dressup.app", "WrongPass")))
                .isInstanceOf(UnauthorizedException.class);
    }
}
