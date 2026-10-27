package lk.crm.api.channel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChannelConnectionRequest(
        @NotBlank @Size(max = 32) String provider,
        @NotBlank @Size(max = 255) String externalAccountId,
        @NotBlank @Size(max = 255) String credentialReference) { }
