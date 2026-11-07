package lk.crm.api.knowledge;

import java.util.List;
import java.util.UUID;

public record BusinessProductKnowledgeContext(
        UUID productId,
        String name,
        String description,
        long priceMinor,
        String currency,
        String status,
        String availabilityStatus,
        Integer availableQuantity,
        String productUrl,
        String customAttributes,
        List<VariantContext> variants,
        List<FactContext> facts) {

    public record VariantContext(
            UUID variantId,
            String name,
            String sku,
            long priceMinor,
            String currency,
            String availabilityStatus,
            Integer availableQuantity,
            String customAttributes) {}

    public record FactContext(UUID productId, String category, String factKey, String factValue, String language) {}
}
