package lk.crm.api.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WebhookInboxRequest(
        @NotBlank @Size(max = 255) String externalEventId,
        @NotBlank @Size(max = 100000) String payload) { }
