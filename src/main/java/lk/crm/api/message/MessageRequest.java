package lk.crm.api.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MessageRequest(
        @NotBlank @Size(max = 16) String direction,
        @NotBlank @Size(max = 32) String messageType,
        @Size(max = 10000) String body,
        @Size(max = 12000) String attachmentMetadata,
        @Size(max = 255) String externalMessageId) {
    public MessageRequest {
        direction = direction == null ? null : direction.toUpperCase();
        messageType = messageType == null ? null : messageType.toUpperCase();
    }
}
