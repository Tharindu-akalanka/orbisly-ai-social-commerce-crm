package lk.crm.api.inventory;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InventoryAdjustmentRequest(
        @NotNull UUID productId,
        UUID variantId,
        int delta,
        @NotBlank @Size(max = 100) String reason,
        @Size(max = 255) String referenceId) { }
