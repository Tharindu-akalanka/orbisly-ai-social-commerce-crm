package lk.crm.api.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final String DUMMY_PASSWORD_HASH = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final AuthenticatedUserLookup users;
    private final SessionTokenRepository sessions;
    private final PasswordEncoder encoder;
    private final AuditEventService auditEvents;
    private final TenantDatabaseContext databaseContext;
    private final SecureRandom random = new SecureRandom();

    public AuthService(
            AuthenticatedUserLookup users,
            SessionTokenRepository sessions,
            PasswordEncoder encoder,
            AuditEventService auditEvents,
            TenantDatabaseContext databaseContext) {
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.auditEvents = auditEvents;
        this.databaseContext = databaseContext;
    }

    @Transactional(noRollbackFor = AuthenticationFailureException.class)
    public LoginResult login(String email, String password) {
        AppUser user = users.findByEmail(email).orElse(null);
        boolean passwordMatches =
                encoder.matches(password, user == null ? DUMMY_PASSWORD_HASH : user.getPasswordHash());
        if (user == null) {
            log.warn("Authentication failed for an unknown account identifier");
            throw new AuthenticationFailureException();
        }
        databaseContext.setTenant(user.getTenantId());
        if (!passwordMatches || isInactive(user)) {
            auditEvents.record(
                    user.getTenantId(),
                    "AUTH_LOGIN_FAILED",
                    "APP_USER",
                    user.getId(),
                    Map.of("reason", passwordMatches ? "ACCOUNT_INACTIVE" : "INVALID_CREDENTIALS"));
            throw new AuthenticationFailureException();
        }
        LoginResult result = issueToken(user);
        auditEvents.record(user.getTenantId(), "AUTH_LOGIN_SUCCEEDED", "APP_USER", user.getId(), Map.of());
        return result;
    }

    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        sessions.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            token.revoke();
            sessions.save(token);
            users.findById(token.getUserId())
                    .ifPresent(user ->
                            auditEvents.record(user.getTenantId(), "AUTH_LOGOUT", "APP_USER", user.getId(), Map.of()));
        });
    }

    public LoginResult rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw new AuthenticationFailureException();
        SessionToken token = sessions.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(hash(rawToken), Instant.now())
                .orElseThrow(AuthenticationFailureException::new);
        token.revoke();
        sessions.save(token);
        AppUser user = users.findById(token.getUserId()).orElseThrow(AuthenticationFailureException::new);
        rejectInactive(user);
        LoginResult result = issueToken(user);
        auditEvents.record(user.getTenantId(), "AUTH_SESSION_ROTATED", "APP_USER", user.getId(), Map.of());
        return result;
    }

    public void revokeAll(UUID userId) {
        var active = sessions.findAllByUserIdAndRevokedAtIsNull(userId);
        active.forEach(SessionToken::revoke);
        sessions.saveAll(active);
    }

    private static void rejectInactive(AppUser user) {
        if (isInactive(user)) throw new AuthenticationFailureException();
    }

    private static boolean isInactive(AppUser user) {
        return "SUSPENDED".equals(user.getStatus()) || "DEACTIVATED".equals(user.getStatus());
    }

    private LoginResult issueToken(AppUser user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiry = Instant.now().plus(8, ChronoUnit.HOURS);
        sessions.save(new SessionToken(user.getId(), hash(raw), expiry));
        return new LoginResult(raw, expiry, user.getId(), user.getTenantId(), user.getEmail(), user.getRole());
    }

    static String hash(String value) {
        try {
            return HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    public record LoginResult(
            String accessToken,
            Instant expiresAt,
            java.util.UUID userId,
            java.util.UUID tenantId,
            String email,
            String role) {}
}
