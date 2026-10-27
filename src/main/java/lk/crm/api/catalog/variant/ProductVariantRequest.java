package lk.crm.api.catalog.variant;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductVariantRequest(
        @NotBlank @Size(max = 180) String name,
        @NotBlank @Size(max = 120) String sku,
        @Min(0) Long priceMinor,
        @Size(max = 32) String availabilityStatus,
        @Size(max = 20000) String customAttributes) { }
