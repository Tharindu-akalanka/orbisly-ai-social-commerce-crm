package lk.crm.api.tenant;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TenantAccessService {
    private final AppUserRepository appUserRepository;

    public TenantAccessService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    public UUID currentTenantId() {
        return current().tenantId();
    }

    public AuthenticatedTenant current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (authentication.getDetails() instanceof AuthenticatedTenant tenant) return tenant;
        return appUserRepository
                .findById(userId)
                .map(u -> new AuthenticatedTenant(u.getTenantId(), u.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User session is invalid"));
    }
}
