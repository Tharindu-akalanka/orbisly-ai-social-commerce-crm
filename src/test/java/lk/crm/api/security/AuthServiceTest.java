package lk.crm.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {
    @Test
    void unknownEmailAndIncorrectPasswordHaveTheSameFailure() {
        AuthenticatedUserLookup users = mock(AuthenticatedUserLookup.class);
        SessionTokenRepository sessions = mock(SessionTokenRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuditEventService auditEvents = mock(AuditEventService.class);
        TenantDatabaseContext databaseContext = mock(TenantDatabaseContext.class);
        AuthService service = new AuthService(users, sessions, encoder, auditEvents, databaseContext);
        AppUser owner = new AppUser(UUID.randomUUID(), "Owner", "owner@example.test", "stored-hash");
        when(users.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        when(users.findByEmail("owner@example.test")).thenReturn(Optional.of(owner));
        when(encoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        AuthenticationFailureException missing = assertThrows(
                AuthenticationFailureException.class, () -> service.login("missing@example.test", "wrong-password"));
        AuthenticationFailureException incorrect = assertThrows(
                AuthenticationFailureException.class, () -> service.login("owner@example.test", "wrong-password"));

        assertEquals(missing.getMessage(), incorrect.getMessage());
        verify(encoder, times(2)).matches(eq("wrong-password"), anyString());
        verify(auditEvents)
                .record(
                        eq(owner.getTenantId()),
                        eq("AUTH_LOGIN_FAILED"),
                        eq("APP_USER"),
                        eq(owner.getId()),
                        eq(java.util.Map.of("reason", "INVALID_CREDENTIALS")));
        verify(databaseContext).setTenant(owner.getTenantId());
        verifyNoInteractions(sessions);
    }

    @Test
    void inactiveAccountWithCorrectPasswordIsAuditedAndCannotReceiveSession() {
        UUID tenantId = UUID.randomUUID();
        AppUser suspended =
                new AppUser(tenantId, "Owner", "owner@example.test", "stored-hash", "TENANT_OWNER", "SUSPENDED");
        AuthenticatedUserLookup users = mock(AuthenticatedUserLookup.class);
        SessionTokenRepository sessions = mock(SessionTokenRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        AuditEventService auditEvents = mock(AuditEventService.class);
        TenantDatabaseContext databaseContext = mock(TenantDatabaseContext.class);
        AuthService service = new AuthService(users, sessions, encoder, auditEvents, databaseContext);
        when(users.findByEmail(suspended.getEmail())).thenReturn(Optional.of(suspended));
        when(encoder.matches("correct-password", suspended.getPasswordHash())).thenReturn(true);

        assertThrows(
                AuthenticationFailureException.class, () -> service.login(suspended.getEmail(), "correct-password"));

        verify(databaseContext).setTenant(tenantId);
        verify(auditEvents)
                .record(
                        eq(tenantId),
                        eq("AUTH_LOGIN_FAILED"),
                        eq("APP_USER"),
                        eq(suspended.getId()),
                        eq(java.util.Map.of("reason", "ACCOUNT_INACTIVE")));
        verifyNoInteractions(sessions);
    }
}
