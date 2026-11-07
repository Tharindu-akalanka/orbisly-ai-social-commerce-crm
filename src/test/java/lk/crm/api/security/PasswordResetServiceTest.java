package lk.crm.api.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordResetServiceTest {

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final String EMAIL = "owner@example.test";

    private AppUser activeUser() {
        return new AppUser(TENANT_ID, "Owner", EMAIL, "stored-hash", "TENANT_OWNER", "ACTIVE");
    }

    private PasswordResetService buildService(
            AppUserRepository users,
            PasswordResetTokenRepository tokens,
            PasswordEncoder encoder,
            AuditEventService auditEvents) {
        return new PasswordResetService(users, tokens, encoder, auditEvents, mock(TenantDatabaseContext.class));
    }

    @Test
    void requestResetReturnsNullForUnknownEmail() {
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
        when(users.findByEmailIgnoreCase("unknown@example.test")).thenReturn(Optional.empty());

        PasswordResetService service =
                buildService(users, tokens, mock(PasswordEncoder.class), mock(AuditEventService.class));

        String raw = service.requestReset("unknown@example.test");

        assertNull(raw, "No token should be returned for an unknown email");
        verify(tokens, never()).save(any());
    }

    @Test
    void requestResetReturnsRawTokenAndRecordsAuditForKnownEmail() {
        AppUser user = activeUser();
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
        AuditEventService auditEvents = mock(AuditEventService.class);
        when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(tokens.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PasswordResetService service = buildService(users, tokens, mock(PasswordEncoder.class), auditEvents);

        String raw = service.requestReset(EMAIL);

        assertNotNull(raw, "A raw token must be returned for a known account");
        verify(tokens).deleteByUserIdAndUsedAtIsNull(user.getId());
        verify(tokens).save(any(PasswordResetToken.class));
        verify(auditEvents)
                .record(eq(TENANT_ID), eq("AUTH_PASSWORD_RESET_REQUESTED"), eq("APP_USER"), eq(user.getId()), anyMap());
    }

    @Test
    void confirmResetUpdatesPasswordAndAudits() {
        AppUser user = activeUser();
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuditEventService auditEvents = mock(AuditEventService.class);

        // Build a valid (non-expired, non-used) token.
        Instant future = Instant.now().plus(10, ChronoUnit.MINUTES);
        String rawToken = "valid-test-token-abc";
        PasswordResetToken prt = new PasswordResetToken(user.getId(), AuthService.hash(rawToken), future);

        when(tokens.findByTokenHash(AuthService.hash(rawToken))).thenReturn(Optional.of(prt));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(encoder.encode(anyString())).thenReturn("new-hash");
        when(users.save(any())).thenReturn(user);
        when(tokens.save(any())).thenReturn(prt);

        PasswordResetService service = buildService(users, tokens, encoder, auditEvents);

        assertDoesNotThrow(() -> service.confirmReset(rawToken, "newSecurePassword123"));

        verify(encoder).encode("newSecurePassword123");
        verify(users).save(user);
        verify(auditEvents)
                .record(eq(TENANT_ID), eq("AUTH_PASSWORD_RESET_COMPLETED"), eq("APP_USER"), eq(user.getId()), anyMap());
    }

    @Test
    void confirmResetRejectsExpiredToken() {
        AppUser user = activeUser();
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);

        // Token already expired.
        Instant past = Instant.now().minus(20, ChronoUnit.MINUTES);
        String rawToken = "expired-token";
        PasswordResetToken prt = new PasswordResetToken(user.getId(), AuthService.hash(rawToken), past);

        when(tokens.findByTokenHash(AuthService.hash(rawToken))).thenReturn(Optional.of(prt));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));

        PasswordResetService service =
                buildService(users, tokens, mock(PasswordEncoder.class), mock(AuditEventService.class));

        assertThrows(
                AuthenticationFailureException.class, () -> service.confirmReset(rawToken, "newSecurePassword123"));
        verify(users, never()).save(any());
    }

    @Test
    void confirmResetRejectsAlreadyUsedToken() {
        AppUser user = activeUser();
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);

        Instant future = Instant.now().plus(10, ChronoUnit.MINUTES);
        String rawToken = "used-token";
        PasswordResetToken prt = new PasswordResetToken(user.getId(), AuthService.hash(rawToken), future);
        prt.markUsed(); // Already consumed.

        when(tokens.findByTokenHash(AuthService.hash(rawToken))).thenReturn(Optional.of(prt));

        PasswordResetService service =
                buildService(users, tokens, mock(PasswordEncoder.class), mock(AuditEventService.class));

        assertThrows(
                AuthenticationFailureException.class, () -> service.confirmReset(rawToken, "newSecurePassword123"));
        verify(users, never()).save(any());
    }

    @Test
    void confirmResetRejectsInactiveAccount() {
        UUID tenantId = UUID.randomUUID();
        AppUser suspended = new AppUser(tenantId, "Owner", EMAIL, "hash", "TENANT_OWNER", "SUSPENDED");
        AppUserRepository users = mock(AppUserRepository.class);
        PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);

        Instant future = Instant.now().plus(10, ChronoUnit.MINUTES);
        String rawToken = "inactive-token";
        PasswordResetToken prt = new PasswordResetToken(suspended.getId(), AuthService.hash(rawToken), future);

        when(tokens.findByTokenHash(AuthService.hash(rawToken))).thenReturn(Optional.of(prt));
        when(users.findById(suspended.getId())).thenReturn(Optional.of(suspended));

        PasswordResetService service =
                buildService(users, tokens, mock(PasswordEncoder.class), mock(AuditEventService.class));

        assertThrows(
                AuthenticationFailureException.class, () -> service.confirmReset(rawToken, "newSecurePassword123"));
        verify(users, never()).save(any());
    }
}
