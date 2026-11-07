package lk.crm.api.team;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.security.AuthService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/team-members")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class TeamMemberController {
    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "CATALOG_MANAGER", "SALES_AGENT", "SUPPORT_AGENT");
    private final TenantAccessService tenantAccess;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditEventService auditEvents;

    public TeamMemberController(
            TenantAccessService tenantAccess,
            AppUserRepository users,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            AuditEventService auditEvents) {
        this.tenantAccess = tenantAccess;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.auditEvents = auditEvents;
    }

    @GetMapping
    public List<TeamMemberResponse> list() {
        return users.findAllByTenantIdOrderByCreatedAtAsc(tenantAccess.currentTenantId()).stream()
                .map(TeamMemberResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamMemberResponse create(@Valid @RequestBody TeamMemberRequest request) {
        String role = request.role().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported team role");
        if (users.existsByEmailIgnoreCase(request.email()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        UUID tenantId = tenantAccess.currentTenantId();
        AppUser user = users.save(new AppUser(
                tenantId,
                request.fullName(),
                request.email(),
                passwordEncoder.encode(request.password()),
                role,
                "ACTIVE"));
        auditEvents.record(tenantId, "TEAM_MEMBER_CREATED", "APP_USER", user.getId(), Map.of("role", role));
        return TeamMemberResponse.from(user);
    }

    @PatchMapping("/{userId}")
    public TeamMemberResponse update(@PathVariable UUID userId, @Valid @RequestBody TeamMemberUpdateRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        UUID currentUserId = (UUID) org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
        if (currentUserId.equals(userId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot modify your own team membership");
        AppUser user = users.findById(userId)
                .filter(candidate -> candidate.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found"));
        if (request.role() == null && request.status() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field is required");
        String oldRole = user.getRole();
        String oldStatus = user.getStatus();
        if (request.role() != null) {
            String role = request.role().toUpperCase(Locale.ROOT);
            if (!ALLOWED_ROLES.contains(role))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported team role");
            user.updateRole(role);
        }
        if (request.status() != null) {
            String status = request.status().toUpperCase(Locale.ROOT);
            if (!Set.of("ACTIVE", "SUSPENDED", "DEACTIVATED").contains(status))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported team status");
            user.updateStatus(status);
            if (!"ACTIVE".equals(status)) authService.revokeAll(user.getId());
        }
        AppUser saved = users.save(user);
        auditEvents.record(
                tenantId,
                "TEAM_MEMBER_UPDATED",
                "APP_USER",
                user.getId(),
                Map.of(
                        "oldRole",
                        oldRole,
                        "newRole",
                        saved.getRole(),
                        "oldStatus",
                        oldStatus,
                        "newStatus",
                        saved.getStatus()));
        return TeamMemberResponse.from(saved);
    }
}
