package lk.crm.api.catalog.variant;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/catalog/products/{productId}/variants")
public class ProductVariantController {
    private final TenantAccessService tenantAccess;
    private final ProductRepository products;
    private final ProductVariantRepository variants;

    public ProductVariantController(TenantAccessService tenantAccess, ProductRepository products, ProductVariantRepository variants) {
        this.tenantAccess = tenantAccess; this.products = products; this.variants = variants;
    }

    @GetMapping
    public List<ProductVariant> list(@PathVariable UUID productId) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireProduct(tenantId, productId);
        return variants.findAllByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    public ProductVariant create(@PathVariable UUID productId, @Valid @RequestBody ProductVariantRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireProduct(tenantId, productId);
        if (variants.existsByTenantIdAndSku(tenantId, request.sku())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Variant SKU already exists");
        String availability = request.availabilityStatus() == null || request.availabilityStatus().isBlank()
                ? "IN_STOCK" : request.availabilityStatus().toUpperCase(Locale.ROOT);
        if (!Set.of("IN_STOCK", "OUT_OF_STOCK", "PREORDER", "UNAVAILABLE").contains(availability)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported availability status");
        }
        return variants.save(new ProductVariant(tenantId, productId, request.name(), request.sku(), request.priceMinor(),
                availability, request.customAttributes()));
    }

    private void requireProduct(UUID tenantId, UUID productId) {
        products.findById(productId).filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
