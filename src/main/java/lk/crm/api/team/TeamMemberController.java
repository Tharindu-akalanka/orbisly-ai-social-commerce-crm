package lk.crm.api.team;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/team-members")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class TeamMemberController {
    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "CATALOG_MANAGER", "SALES_AGENT", "SUPPORT_AGENT");
    private final TenantAccessService tenantAccess;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public TeamMemberController(TenantAccessService tenantAccess, AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.tenantAccess = tenantAccess; this.users = users; this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<TeamMemberResponse> list() {
        return users.findAllByTenantIdOrderByCreatedAtAsc(tenantAccess.currentTenantId())
                .stream().map(TeamMemberResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamMemberResponse create(@Valid @RequestBody TeamMemberRequest request) {
        String role = request.role().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported team role");
        if (users.existsByEmailIgnoreCase(request.email())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        UUID tenantId = tenantAccess.currentTenantId();
        AppUser user = users.save(new AppUser(tenantId, request.fullName(), request.email(),
                passwordEncoder.encode(request.password()), role, "ACTIVE"));
        return TeamMemberResponse.from(user);
    }
}
