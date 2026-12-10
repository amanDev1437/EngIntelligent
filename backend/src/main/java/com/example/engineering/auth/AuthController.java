package com.example.engineering.auth;

import java.time.Instant;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final RoleRepository roles;
    private final RefreshTokenRepository refreshTokens;
    private final JwtEncoder jwt;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public AuthController(UserRepository users, RoleRepository roles, RefreshTokenRepository refreshTokens, JwtEncoder jwt) {
        this.users = users;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.jwt = jwt;
    }

    public record Credentials(@Email @NotBlank String email, @NotBlank @Size(min = 12, max = 128) String password) {
    }

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody Credentials request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new IllegalArgumentException("Email is already registered");
        AppUser user = users.save(new AppUser(email, passwords.encode(request.password()), roles.findByName("ENGINEER").orElseThrow()));
        return token(user);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Credentials request) {
        AppUser user = users.findByEmail(request.email().trim().toLowerCase()).orElseThrow(AuthFailure::new);
        if (!passwords.matches(request.password(), user.getPasswordHash())) throw new AuthFailure();
        return token(user);
    }

    @PostMapping("/refresh")
    @Transactional
    public Map<String, Object> refresh(@RequestBody Map<String, String> request) {
        String raw = request.get("refreshToken");
        if (raw == null || raw.length() > 256) throw new IllegalArgumentException("Invalid refresh token");
        var stored = refreshTokens.findByTokenHash(hashRefresh(raw)).filter(RefreshToken::isActive).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        stored.revoke();
        return token(users.findById(stored.getUserId()).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token")));
    }

    @PostMapping("/logout")
    @Transactional
    public Map<String, String> logout(@RequestBody Map<String, String> request) {
        String raw = request.get("refreshToken");
        if (raw != null && raw.length() <= 256)
            refreshTokens.findByTokenHash(hashRefresh(raw)).filter(RefreshToken::isActive).ifPresent(RefreshToken::revoke);
        return Map.of("status", "ok");
    }

    private Map<String, Object> token(AppUser user) {
        Instant now = Instant.now();
        var roleNames = user.getRoles().stream().map(Role::getName).toList();
        var claims = JwtClaimsSet.builder().issuer("engineering-intelligence").issuedAt(now).expiresAt(now.plusSeconds(900)).subject(user.getId().toString()).claim("email", user.getEmail()).claim("roles", roleNames).build();
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(user.getId(), hashRefresh(refresh), now.plusSeconds(30L * 24 * 3600)));
        return Map.of("accessToken", jwt.encode(JwtEncoderParameters.from(claims)).getTokenValue(), "refreshToken", refresh, "tokenType", "Bearer", "expiresIn", 900, "user", Map.of("id", user.getId(), "email", user.getEmail(), "roles", roleNames));
    }

    private String hashRefresh(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
