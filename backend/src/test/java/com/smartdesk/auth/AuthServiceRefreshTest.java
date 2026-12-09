package com.smartdesk.auth;

import com.smartdesk.common.api.ApiException;
import com.smartdesk.config.AppProperties;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import com.smartdesk.users.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceRefreshTest {

    @Mock
    private UserRepository users;
    @Mock
    private RefreshTokenRepository refreshTokens;
    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private LoginRateLimiter rateLimiter;

    private AuthService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, refreshTokens, jwtService, passwordEncoder,
                new AppProperties(), rateLimiter);
        user = new User();
        user.setName("Ana");
        user.setEmail("ana@x.dev");
        user.setRole(Role.ADMIN);
        user.setActive(true);
    }

    private RefreshToken token(Instant revokedAt, UUID replacedBy) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setFamilyId(UUID.randomUUID());
        token.setExpiresAt(Instant.now().plusSeconds(3600));
        token.setRevokedAt(revokedAt);
        token.setReplacedBy(replacedBy);
        return token;
    }

    @Test
    void replayInsideGraceOnlyRenewsTheAccessToken() {
        when(refreshTokens.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token(Instant.now().minusSeconds(5), UUID.randomUUID())));
        when(jwtService.generateAccessToken(user)).thenReturn("novo-access");

        AuthService.RefreshResult result = service.refresh("token-antigo");

        assertEquals("novo-access", result.accessToken());
        assertNull(result.refreshToken(), "não deve emitir outro refresh token na janela de graça");
        verify(refreshTokens, never()).save(any());
        verify(refreshTokens, never()).revokeFamily(any(), any());
    }

    @Test
    void replayOutsideGraceRevokesTheFamily() {
        RefreshToken token = token(Instant.now().minusSeconds(60), UUID.randomUUID());
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThrows(ApiException.class, () -> service.refresh("token-antigo"));
        verify(refreshTokens).revokeFamily(eq(token.getFamilyId()), any());
    }

    @Test
    void expiredTokenAlsoRevokesTheFamily() {
        RefreshToken token = token(null, null);
        token.setExpiresAt(Instant.now().minusSeconds(1));
        when(refreshTokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        assertThrows(ApiException.class, () -> service.refresh("token-antigo"));
        verify(refreshTokens).revokeFamily(eq(token.getFamilyId()), any());
    }
}
