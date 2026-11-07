package lk.crm.api.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class TenantAccessServiceTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesTenantFromAuthenticatedSessionDetailsWithoutAnUnscopedUserQuery() {
        AppUserRepository users = mock(AppUserRepository.class);
        UUID tenantId = UUID.randomUUID();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(UUID.randomUUID(), null, List.of());
        authentication.setDetails(new AuthenticatedTenant(tenantId, UUID.randomUUID()));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        UUID resolved = new TenantAccessService(users).currentTenantId();

        assertThat(resolved).isEqualTo(tenantId);
        verifyNoInteractions(users);
    }
}
