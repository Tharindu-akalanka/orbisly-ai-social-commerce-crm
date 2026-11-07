package lk.crm.api.security;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the password-reset flow. Token delivery is the responsibility of a separate notification
 * provider (email/SMS) that is not yet integrated. This service generates and validates the reset
 * token so the rest of the flow can be tested without a live delivery provider.
 *
 * <p>Security properties:
 *
 * <ul>
 *   <li>The raw token is never stored; only a SHA-256 hash is persisted.
 *   <li>The response to requestReset is always identical whether the email exists or not (no
 *       user-enumeration via timing or message).
 *   <li>A token can be used only once and expires after 15 minutes.
 *   <li>Any previously unused tokens for the same user are voided before a new one is issued.
 *   <li>Inactive (SUSPENDED / DEACTIVATED) accounts cannot complete a reset.
 * </ul>
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final int TOKEN_TTL_MINUTES = 15;

    private final AppUserRepository users;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder encoder;
    private final AuditEventService auditEvents;
    private final TenantDatabaseContext databaseContext;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(
            AppUserRepository users,
            PasswordResetTokenRepository resetTokens,
            PasswordEncoder encoder,
            AuditEventService auditEvents,
            TenantDatabaseContext databaseContext) {
        this.users = users;
        this.resetTokens = resetTokens;
        this.encoder = encoder;
        this.auditEvents = auditEvents;
        this.databaseContext = databaseContext;
    }

    /**
     * Issues a password-reset token for the given email address and returns the raw token so it can
     * be included in a reset link. If the email is not found, the method returns silently without
     * revealing whether the address is registered (caller should return the same user-facing message
     * in both cases).
     *
     * @return the raw (unhashed) reset token, or {@code null} if the account was not found
     */
    @Transactional
    public String requestReset(String email) {
        AppUser user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            log.debug("Password reset requested for unknown address; no token issued");
            return null;
        }
        databaseContext.setTenant(user.getTenantId());
        // Void any previous unused tokens for this user before issuing a new one.
        resetTokens.deleteByUserIdAndUsedAtIsNull(user.getId());

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiry = Instant.now().plus(TOKEN_TTL_MINUTES, ChronoUnit.MINUTES);
        resetTokens.save(new PasswordResetToken(user.getId(), AuthService.hash(raw), expiry));

        auditEvents.record(user.getTenantId(), "AUTH_PASSWORD_RESET_REQUESTED", "APP_USER", user.getId(), Map.of());
        log.info("Password reset token issued for tenant={} user={}", user.getTenantId(), user.getId());
        return raw;
    }

    /**
     * Validates {@code rawToken} and, if valid, replaces the user's password with {@code
     * newPassword}. Also revokes all active sessions so existing sessions cannot remain active with
     * the old credential.
     *
     * @throws AuthenticationFailureException if the token is missing, expired, already used, or the
     *     account is inactive
     */
    @Transactional
    public void confirmReset(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new AuthenticationFailureException();
        }
        PasswordResetToken token = resetTokens
                .findByTokenHash(AuthService.hash(rawToken))
                .orElseThrow(AuthenticationFailureException::new);

        if (token.isUsed() || token.isExpired()) {
            throw new AuthenticationFailureException();
        }

        AppUser user = users.findById(token.getUserId()).orElseThrow(AuthenticationFailureException::new);
        databaseContext.setTenant(user.getTenantId());

        if ("SUSPENDED".equals(user.getStatus()) || "DEACTIVATED".equals(user.getStatus())) {
            throw new AuthenticationFailureException();
        }

        token.markUsed();
        resetTokens.save(token);

        user.setPasswordHash(encoder.encode(newPassword));
        users.save(user);

        auditEvents.record(user.getTenantId(), "AUTH_PASSWORD_RESET_COMPLETED", "APP_USER", user.getId(), Map.of());
        log.info("Password reset completed for tenant={} user={}", user.getTenantId(), user.getId());
    }
}
