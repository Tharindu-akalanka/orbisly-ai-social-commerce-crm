package lk.crm.api.security;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class AuthenticatedUserLookupTest {
    @Test
    void scopesUserLookupToValidatedSessionUserBeforeQuerying() {
        AppUserRepository users = mock(AppUserRepository.class);
        TenantDatabaseContext databaseContext = mock(TenantDatabaseContext.class);
        UUID userId = UUID.randomUUID();
        when(users.findById(userId)).thenReturn(Optional.empty());

        new AuthenticatedUserLookup(users, databaseContext).findById(userId);

        InOrder order = inOrder(databaseContext, users);
        order.verify(databaseContext).setAuthUser(userId);
        order.verify(users).findById(userId);
    }

    @Test
    void scopesLoginLookupToTheRequestedEmail() {
        AppUserRepository users = mock(AppUserRepository.class);
        TenantDatabaseContext databaseContext = mock(TenantDatabaseContext.class);
        String email = "owner@example.test";
        when(users.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());

        new AuthenticatedUserLookup(users, databaseContext).findByEmail(email);

        InOrder order = inOrder(databaseContext, users);
        order.verify(databaseContext).setAuthEmail(email);
        order.verify(users).findByEmailIgnoreCase(email);
    }
}
