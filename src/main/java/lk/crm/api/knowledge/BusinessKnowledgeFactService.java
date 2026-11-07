package lk.crm.api.knowledge;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lk.crm.api.catalog.Product;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.inventory.InventoryBalance;
import lk.crm.api.inventory.InventoryBalanceRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BusinessKnowledgeFactService {
    private final BusinessKnowledgeFactRepository facts;
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryBalanceRepository balances;

    public BusinessKnowledgeFactService(
            BusinessKnowledgeFactRepository facts,
            ProductRepository products,
            ProductVariantRepository variants,
            InventoryBalanceRepository balances) {
        this.facts = facts;
        this.products = products;
        this.variants = variants;
        this.balances = balances;
    }

    public List<BusinessKnowledgeFact> relevant(
            UUID tenantId, UUID productId, String language, String query, int limit) {
        validateProduct(tenantId, productId);
        String normalizedLanguage = language == null ? "en" : language.trim().toLowerCase(Locale.ROOT);
        if (!normalizedLanguage.matches("[a-z]{2,16}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid language");
        if (limit < 1 || limit > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be between 1 and 100");
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        if (normalizedQuery != null && normalizedQuery.length() > 160)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query is too long");
        return facts.findRelevant(tenantId, productId, normalizedLanguage, normalizedQuery, PageRequest.of(0, limit))
                .getContent();
    }

    public void validateProduct(UUID tenantId, UUID productId) {
        if (productId != null && !products.existsByIdAndTenantId(productId, tenantId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
    }

    public BusinessProductKnowledgeContext productContext(UUID tenantId, UUID productId, String language) {
        validateProduct(tenantId, productId);
        Product product = products.findByIdAndTenantId(productId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        List<InventoryBalance> stock = balances.findAllByTenantIdAndProductIdOrderByUpdatedAtDesc(tenantId, productId);
        var variantContexts = variants.findAllByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId).stream()
                .map(variant -> {
                    Integer available = stock.stream()
                            .filter(balance -> variant.getId().equals(balance.getVariantId()))
                            .map(InventoryBalance::getAvailable)
                            .findFirst()
                            .orElse(null);
                    long price = variant.getPriceMinor() == null ? product.getPriceMinor() : variant.getPriceMinor();
                    return new BusinessProductKnowledgeContext.VariantContext(
                            variant.getId(),
                            variant.getName(),
                            variant.getSku(),
                            price,
                            product.getCurrency(),
                            variant.getAvailabilityStatus(),
                            available,
                            variant.getCustomAttributes());
                })
                .toList();
        Integer baseAvailable = stock.stream()
                .filter(balance -> balance.getVariantId() == null)
                .map(InventoryBalance::getAvailable)
                .findFirst()
                .orElse(null);
        var factContexts = relevant(tenantId, productId, language, null, 100).stream()
                .map(fact -> new BusinessProductKnowledgeContext.FactContext(
                        fact.getProductId(),
                        fact.getCategory(),
                        fact.getFactKey(),
                        fact.getFactValue(),
                        fact.getLanguage()))
                .toList();
        return new BusinessProductKnowledgeContext(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPriceMinor(),
                product.getCurrency(),
                product.getStatus(),
                product.getAvailabilityStatus(),
                baseAvailable,
                product.getProductUrl(),
                product.getCustomAttributes(),
                variantContexts,
                factContexts);
    }
}
