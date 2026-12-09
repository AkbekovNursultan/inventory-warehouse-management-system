package kg.iwu.warehouse.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(15);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final JwtTokenService jwtTokens;
    private final long refreshTokenDays;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            JwtTokenService jwtTokens,
            @Value("${app.security.refresh-token-days}") long refreshTokenDays) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.jwtTokens = jwtTokens;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Invalid credentials");
        }
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username().trim(), request.password()));
        UserEntity user = users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user disappeared"));
        return issueTokens(user);
    }

    @Transactional
    public AuthDtos.TokenResponse refresh(String rawToken) {
        Instant now = Instant.now();
        RefreshTokenEntity current = refreshTokens.findByHashForUpdate(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        UserEntity user = current.getUser();
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now) || !user.isActive()) {
            current.revoke(now);
            throw new InvalidRefreshTokenException();
        }

        current.revoke(now);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByHashForUpdate(hash(rawToken))
                .ifPresent(token -> token.revoke(Instant.now()));
    }

    private AuthDtos.TokenResponse issueTokens(UserEntity user) {
        Instant now = Instant.now();
        Instant accessExpiresAt = now.plus(ACCESS_TOKEN_LIFETIME);
        String accessToken = jwtTokens.createAccessToken(user, accessExpiresAt);
        String refreshToken = generateRefreshToken();
        refreshTokens.save(new RefreshTokenEntity(
                user,
                hash(refreshToken),
                now.plus(Duration.ofDays(refreshTokenDays))));
        return new AuthDtos.TokenResponse(
                accessToken,
                refreshToken,
                "Bearer",
                ACCESS_TOKEN_LIFETIME.toSeconds());
    }

    private static String generateRefreshToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }
}
