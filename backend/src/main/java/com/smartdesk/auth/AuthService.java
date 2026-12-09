package com.smartdesk.auth;

import com.smartdesk.auth.AuthDtos.LoginRequest;
import com.smartdesk.auth.AuthDtos.RegisterRequest;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.config.AppProperties;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import com.smartdesk.users.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final Duration REFRESH_GRACE = Duration.ofSeconds(30);

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final LoginRateLimiter rateLimiter;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens, JwtService jwtService,
                       PasswordEncoder passwordEncoder, AppProperties properties, LoginRateLimiter rateLimiter) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
    }

    public record LoginResult(String accessToken, String refreshToken, User user) {
    }

    public record RefreshResult(String accessToken, String refreshToken, User user) {
    }

    private record IssuedToken(RefreshToken entity, String raw) {
    }

    @Transactional
    public User register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("E-mail já cadastrado");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CLIENTE);
        user.setActive(true);
        return users.save(user);
    }

    @Transactional
    public LoginResult login(LoginRequest request, String ip) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        rateLimiter.check(email, ip);

        Optional<User> found = users.findByEmailIgnoreCase(email);
        if (found.isEmpty() || !found.get().isActive()
                || !passwordEncoder.matches(request.password(), found.get().getPasswordHash())) {
            rateLimiter.fail(email, ip);
            throw ApiException.unauthorized("Credenciais inválidas");
        }

        User user = found.get();
        rateLimiter.success(email, ip);
        IssuedToken issued = issue(user, UUID.randomUUID());
        return new LoginResult(jwtService.generateAccessToken(user), issued.raw(), user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public RefreshResult refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("Sessão expirada");
        }
        RefreshToken token = refreshTokens.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("Sessão inválida"));

        Instant now = Instant.now();
        if (token.getExpiresAt().isBefore(now) || !token.getUser().isActive()) {
            refreshTokens.revokeFamily(token.getFamilyId(), now);
            throw ApiException.unauthorized("Sessão expirada");
        }

        if (token.getRevokedAt() != null) {
            boolean withinGrace = token.getReplacedBy() != null
                    && token.getRevokedAt().plus(REFRESH_GRACE).isAfter(now);
            if (!withinGrace) {
                // Reuso de um token já rotacionado fora da janela: possível roubo.
                // noRollbackFor garante que a revogação seja persistida apesar do 401.
                refreshTokens.revokeFamily(token.getFamilyId(), now);
                throw ApiException.unauthorized("Sessão inválida");
            }
            // Corrida entre abas: devolve só um novo access token, sem girar o refresh de novo.
            return new RefreshResult(jwtService.generateAccessToken(token.getUser()), null, token.getUser());
        }

        token.setRevokedAt(now);
        IssuedToken issued = issue(token.getUser(), token.getFamilyId());
        token.setReplacedBy(issued.entity().getId());
        return new RefreshResult(jwtService.generateAccessToken(token.getUser()), issued.raw(), token.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(sha256(rawToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), Instant.now()));
    }

    private IssuedToken issue(User user, UUID familyId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setFamilyId(familyId);
        token.setTokenHash(sha256(raw));
        token.setExpiresAt(Instant.now().plus(properties.getJwt().getRefreshTtl()));
        token.setCreatedAt(Instant.now());
        refreshTokens.save(token);
        return new IssuedToken(token, raw);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }
}
