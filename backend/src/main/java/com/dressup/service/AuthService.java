package com.dressup.service;

import com.dressup.dto.*;
import com.dressup.entity.User;
import com.dressup.entity.UserPreferences;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.UnauthorizedException;
import com.dressup.repository.UserPreferencesRepository;
import com.dressup.repository.UserRepository;
import com.dressup.security.JwtService;
import com.dressup.security.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper dtoMapper;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String googleClientId;
    private final long jwtExpirationMs;

    public AuthService(
            UserRepository userRepository,
            UserPreferencesRepository preferencesRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            DtoMapper dtoMapper,
            HttpClient httpClient,
            ObjectMapper objectMapper,
            @Value("${dressup.google.client-id:}") String googleClientId,
            @Value("${dressup.jwt.expiration-ms:86400000}") long jwtExpirationMs) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dtoMapper = dtoMapper;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.googleClientId = googleClientId != null ? googleClientId.trim() : "";
        this.jwtExpirationMs = jwtExpirationMs;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists.");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAuthProvider(User.AuthProvider.LOCAL);

        User saved = userRepository.save(user);
        ensurePreferences(saved);
        return buildAuthResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse googleLogin(GoogleAuthRequest request) {
        if (googleClientId.isEmpty()) {
            throw new BadRequestException(
                    "Google Sign-In is not configured on this server. Set GOOGLE_CLIENT_ID in .env to enable Google authentication.");
        }

        JsonNode tokenInfo = verifyGoogleIdToken(request.idToken());
        String aud = tokenInfo.path("aud").asText("");
        if (!googleClientId.equals(aud)) {
            throw new UnauthorizedException("Google token audience does not match this application.");
        }

        String emailVerified = tokenInfo.path("email_verified").asText("false");
        if (!"true".equalsIgnoreCase(emailVerified)) {
            throw new UnauthorizedException("Google account email is not verified.");
        }

        String sub = tokenInfo.path("sub").asText("");
        String email = tokenInfo.path("email").asText("").trim().toLowerCase();
        String name = tokenInfo.path("name").asText("DRESSUP Member").trim();
        String picture = tokenInfo.path("picture").asText(null);

        if (sub.isEmpty() || email.isEmpty()) {
            throw new UnauthorizedException("Invalid Google profile payload.");
        }

        User user = userRepository.findByGoogleSub(sub)
                .or(() -> userRepository.findByEmailIgnoreCase(email))
                .orElseGet(() -> {
                    User created = new User();
                    created.setEmail(email);
                    created.setName(name);
                    created.setAuthProvider(User.AuthProvider.GOOGLE);
                    return created;
                });

        user.setGoogleSub(sub);
        if (user.getProfilePhotoUrl() == null && picture != null && !picture.isBlank()) {
            user.setProfilePhotoUrl(picture);
        }
        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(name);
        }

        User saved = userRepository.save(user);
        ensurePreferences(saved);
        return buildAuthResponse(saved);
    }

    private JsonNode verifyGoogleIdToken(String idToken) {
        try {
            String encoded = URLEncoder.encode(idToken.trim(), StandardCharsets.UTF_8);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + encoded))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Google sign-in token verification failed.");
            }
            return objectMapper.readTree(response.body());
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Unable to verify Google sign-in token at this time.");
        }
    }

    private void ensurePreferences(User user) {
        if (preferencesRepository.findByUserId(user.getId()).isEmpty()) {
            UserPreferences prefs = new UserPreferences();
            prefs.setUser(user);
            prefs.setPreferredStyles("[]");
            prefs.setFavouriteColours("[]");
            user.setPreferences(preferencesRepository.save(prefs));
        }
    }

    private AuthResponse buildAuthResponse(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtExpirationMs, dtoMapper.toUserSummary(user));
    }
}
