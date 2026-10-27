package lk.crm.api.business;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BusinessProfileRequest(
        @NotBlank @Size(max = 160) String businessName,
        @Size(max = 2000) String description,
        @NotBlank @Size(max = 10000) String supportedLanguages,
        @NotBlank @Size(max = 32) String replyTone,
        @Size(max = 20000) String customRules,
        @Size(max = 10000) String enabledActions
) { }
