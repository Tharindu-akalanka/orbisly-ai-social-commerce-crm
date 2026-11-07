package lk.crm.api.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

class TenantRlsAspectTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void setsTenantBeforeControllerAndCommitsAfterItReturns() throws Throwable {
        TenantAccessService tenantAccess = mock(TenantAccessService.class);
        TenantDatabaseContext databaseContext = mock(TenantDatabaseContext.class);
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        TransactionStatus status = mock(TransactionStatus.class);
        ProceedingJoinPoint invocation = mock(ProceedingJoinPoint.class);
        UUID tenantId = UUID.randomUUID();
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(status);
        when(invocation.proceed()).thenReturn("ok");
        SecurityContextHolder.getContext()
                .setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(UUID.randomUUID(), null, List.of()));
        TenantRlsAspect aspect = new TenantRlsAspect(tenantAccess, databaseContext, transactionManager);

        Object result = aspect.setTenantContext(invocation);

        assertThat(result).isEqualTo("ok");
        verify(databaseContext).setTenant(tenantId);
        verify(transactionManager).commit(status);
    }
}
