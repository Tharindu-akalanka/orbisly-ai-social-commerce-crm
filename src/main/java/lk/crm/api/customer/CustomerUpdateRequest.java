package lk.crm.api.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CustomerUpdateRequest(
        @Pattern(regexp = ".*\\S.*") @Size(max = 160) String displayName,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @Size(max = 16) String preferredLanguage,
        @Size(max = 20) List<@NotBlank @Size(max = 32) String> tags,
        UUID assignedUserId,
        @Size(max = 20) Map<@NotBlank @Size(max = 64) String, Boolean> communicationPreferences) {}
