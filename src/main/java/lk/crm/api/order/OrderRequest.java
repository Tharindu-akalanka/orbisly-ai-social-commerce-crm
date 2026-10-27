package lk.crm.api.order;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequest(@NotNull UUID customerId, @NotEmpty List<@Valid Item> items) {
    public record Item(@NotNull UUID productId, UUID variantId, @Positive int quantity) { }
}
