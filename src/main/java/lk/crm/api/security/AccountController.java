package lk.crm.api.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUser;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.AuthenticatedTenant;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Allows the currently authenticated user to view and update their own account profile. */
@RestController
@RequestMapping("/api/v1/account")
@PreAuthorize("isAuthenticated()")
public class AccountController {

    private final TenantAccessService tenantAccess;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final AuditEventService auditEvents;
    private final AuthService authService;

    public AccountController(
            TenantAccessService tenantAccess,
            AppUserRepository users,
            PasswordEncoder encoder,
            AuditEventService auditEvents,
            AuthService authService) {
        this.tenantAccess = tenantAccess;
        this.users = users;
        this.encoder = encoder;
        this.auditEvents = auditEvents;
        this.authService = authService;
    }

    @GetMapping
    public AccountProfileResponse profile() {
        AuthenticatedTenant auth = tenantAccess.current();
        AppUser user =
                users.findById(auth.userId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new AccountProfileResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getStatus());
    }

    @PatchMapping
    public AccountProfileResponse update(@Valid @RequestBody AccountUpdateRequest request) {
        AuthenticatedTenant auth = tenantAccess.current();
        UUID tenantId = auth.tenantId();
        AppUser user =
                users.findById(auth.userId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        boolean nameChanged = false;
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
            nameChanged = true;
        }

        boolean passwordChanged = false;
        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !encoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Current password is incorrect.");
            }
            user.setPasswordHash(encoder.encode(request.newPassword()));
            passwordChanged = true;
        }

        users.save(user);

        if (nameChanged) {
            auditEvents.record(tenantId, "ACCOUNT_NAME_UPDATED", "APP_USER", user.getId(), Map.of());
        }
        if (passwordChanged) {
            // Revoke all existing sessions so the user must sign in with the new password.
            authService.revokeAll(user.getId());
            auditEvents.record(tenantId, "ACCOUNT_PASSWORD_CHANGED", "APP_USER", user.getId(), Map.of());
        }

        return new AccountProfileResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getStatus());
    }

    public record AccountProfileResponse(UUID id, String fullName, String email, String role, String status) {}

    public record AccountUpdateRequest(
            String fullName,
            String currentPassword,
            @Size(min = 12) String newPassword) {}
}
