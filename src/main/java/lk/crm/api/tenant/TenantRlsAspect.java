package lk.crm.api.tenant;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantRlsAspect {
    private final TenantAccessService tenantAccess;
    private final TenantDatabaseContext databaseContext;
    private final TransactionTemplate transactionTemplate;

    public TenantRlsAspect(
            TenantAccessService tenantAccess,
            TenantDatabaseContext databaseContext,
            PlatformTransactionManager transactionManager) {
        this.tenantAccess = tenantAccess;
        this.databaseContext = databaseContext;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Around("@within(org.springframework.web.bind.annotation.RestController)")
    public Object setTenantContext(ProceedingJoinPoint invocation) throws Throwable {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (skipRequest()
                || authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UUID)) return invocation.proceed();

        UUID tenantId = tenantAccess.currentTenantId();
        try {
            return transactionTemplate.execute(status -> {
                databaseContext.setTenant(tenantId);
                try {
                    return invocation.proceed();
                } catch (Throwable throwable) {
                    throw new ControllerInvocationFailure(throwable);
                }
            });
        } catch (ControllerInvocationFailure failure) {
            throw failure.getCause();
        }
    }

    private boolean skipRequest() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) return false;
        HttpServletRequest request = attributes.getRequest();
        String path = request.getRequestURI();
        return path.equals("/api/v1/tenants")
                || path.equals("/api/v1/auth/login")
                || path.equals("/api/v1/system/health")
                || path.startsWith("/actuator/");
    }

    private static final class ControllerInvocationFailure extends RuntimeException {
        private ControllerInvocationFailure(Throwable cause) {
            super(cause);
        }
    }
}
