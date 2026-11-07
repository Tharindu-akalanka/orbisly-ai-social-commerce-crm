package lk.crm.api.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record AiPreviewRequest(
        @NotBlank @Size(max = 4000) String message,
        @Size(max = 16) String language,
        UUID conversationId,
        UUID productId) {}
