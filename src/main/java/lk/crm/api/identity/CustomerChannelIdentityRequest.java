package lk.crm.api.identity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerChannelIdentityRequest(
        @NotBlank @Size(max = 32) String channel,
        @NotBlank @Size(max = 255) String externalIdentityId,
        @Size(max = 160) String displayName) { }
