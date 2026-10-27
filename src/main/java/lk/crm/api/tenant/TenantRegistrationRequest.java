package lk.crm.api.tenant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record TenantRegistrationRequest(
        @NotBlank @Size(max = 160) String businessName,
        @NotBlank @Size(max = 3) String currency,
        @NotBlank @Size(max = 120) String ownerName,
        @NotBlank @Email @Size(max = 254) String ownerEmail,
        @NotBlank @Size(min = 12, max = 128) String password
) {
}
