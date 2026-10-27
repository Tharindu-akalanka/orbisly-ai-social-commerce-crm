package lk.crm.api.channel;

import jakarta.validation.constraints.Size;

public record ChannelConnectionUpdateRequest(@Size(max = 255) String credentialReference,
                                             @Size(max = 32) String status) { }
