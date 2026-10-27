package lk.crm.api.team;

import java.time.Instant;
import java.util.UUID;

import lk.crm.api.tenant.AppUser;

public record TeamMemberResponse(UUID id, String fullName, String email, String role, String status, Instant createdAt) {
    static TeamMemberResponse from(AppUser user) {
        return new TeamMemberResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getStatus(), user.getCreatedAt());
    }
}
