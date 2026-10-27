package lk.crm.api.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final SessionTokenRepository sessions;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    public AuthService(AppUserRepository users, SessionTokenRepository sessions, PasswordEncoder encoder) {
        this.users = users; this.sessions = sessions; this.encoder = encoder;
    }

    public LoginResult login(String email, String password) {
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        rejectInactive(user);
        if (!encoder.matches(password, user.getPasswordHash())) throw new IllegalArgumentException("Invalid email or password");
        return issueToken(user);
    }

    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        sessions.findByTokenHash(hash(rawToken)).ifPresent(token -> { token.revoke(); sessions.save(token); });
    }

    public LoginResult rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw new IllegalArgumentException("Authentication required");
        SessionToken token = sessions.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), Instant.now())
                .orElseThrow(() -> new IllegalArgumentException("Session is invalid or expired"));
        token.revoke(); sessions.save(token);
        AppUser user = users.findById(token.getUserId()).orElseThrow(() -> new IllegalArgumentException("User is invalid"));
        rejectInactive(user);
        return issueToken(user);
    }

    public void revokeAll(UUID userId) {
        var active = sessions.findAllByUserIdAndRevokedAtIsNull(userId);
        active.forEach(SessionToken::revoke);
        sessions.saveAll(active);
    }

    private static void rejectInactive(AppUser user) {
        if ("SUSPENDED".equals(user.getStatus()) || "DEACTIVATED".equals(user.getStatus())) {
            throw new IllegalArgumentException("User account is not active");
        }
    }

    private LoginResult issueToken(AppUser user) {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiry = Instant.now().plus(8, ChronoUnit.HOURS);
        sessions.save(new SessionToken(user.getId(), hash(raw), expiry));
        return new LoginResult(raw, expiry, user.getId(), user.getTenantId(), user.getEmail(), user.getRole());
    }

    static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception exception) { throw new IllegalStateException("SHA-256 is unavailable", exception); }
    }

    public record LoginResult(String accessToken, Instant expiresAt, java.util.UUID userId, java.util.UUID tenantId, String email, String role) { }
}
