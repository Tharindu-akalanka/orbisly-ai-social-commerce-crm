package lk.crm.api.catalog;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 2000) String description,
        @Min(0) long priceMinor,
        @NotBlank @Size(min = 3, max = 3) String currency,
        @Size(max = 120) String sku,
        @Size(max = 32) String availabilityStatus,
        @Size(max = 1000) String productUrl,
        @Size(max = 20000) String customAttributes,
        @Min(0) Integer initialQuantity) {
    public ProductRequest(
            String name,
            String description,
            long priceMinor,
            String currency,
            String sku,
            String availabilityStatus,
            String productUrl,
            String customAttributes) {
        this(name, description, priceMinor, currency, sku, availabilityStatus, productUrl, customAttributes, null);
    }
}
