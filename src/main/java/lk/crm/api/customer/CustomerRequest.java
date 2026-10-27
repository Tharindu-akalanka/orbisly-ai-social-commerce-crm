package lk.crm.api.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 160) String displayName,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @NotBlank @Size(max = 16) String preferredLanguage
) { }
