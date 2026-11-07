package lk.crm.api.security;

import java.util.Optional;
import java.util.UUID;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticatedUserLookup {
    private final AppUserRepository users;
    private final TenantDatabaseContext databaseContext;

    public AuthenticatedUserLookup(AppUserRepository users, TenantDatabaseContext databaseContext) {
        this.users = users;
        this.databaseContext = databaseContext;
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByEmail(String email) {
        databaseContext.setAuthEmail(email);
        return users.findByEmailIgnoreCase(email);
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findById(UUID userId) {
        databaseContext.setAuthUser(userId);
        return users.findById(userId);
    }
}
