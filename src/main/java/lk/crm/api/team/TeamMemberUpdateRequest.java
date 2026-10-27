package lk.crm.api.team;

import jakarta.validation.constraints.Size;

public record TeamMemberUpdateRequest(
        @Size(max = 32) String role,
        @Size(max = 32) String status) { }
