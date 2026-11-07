package lk.crm.api.catalog;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class ProductController {
    private final ProductRepository products;
    private final TenantAccessService tenantAccess;
    private final AuditEventService auditEvents;
    private final lk.crm.api.inventory.InventoryBalanceRepository balances;
    private final lk.crm.api.inventory.InventoryMovementRepository movements;

    public ProductController(
            ProductRepository products,
            TenantAccessService tenantAccess,
            AuditEventService auditEvents,
            lk.crm.api.inventory.InventoryBalanceRepository balances,
            lk.crm.api.inventory.InventoryMovementRepository movements) {
        this.products = products;
        this.tenantAccess = tenantAccess;
        this.auditEvents = auditEvents;
        this.balances = balances;
        this.movements = movements;
    }

    @GetMapping
    public List<Product> list() {
        return products.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/search")
    public List<Product> search(@RequestParam("q") String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isBlank()) return List.of();
        return products.findTop50ByTenantIdAndNameContainingIgnoreCaseOrderByCreatedAtDesc(
                tenantAccess.currentTenantId(), normalized);
    }

    @GetMapping("/page")
    public Page<Product> page(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return products.findAllByTenantId(tenantAccess.currentTenantId(), PageRequest.of(page, boundedSize(size)));
    }

    private static int boundedSize(int size) {
        return Math.max(1, Math.min(size, 100));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Product create(@Valid @RequestBody ProductRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        Product product = products.saveAndFlush(new Product(
                tenantAccess.currentTenantId(),
                request.name(),
                request.description(),
                request.priceMinor(),
                request.currency().toUpperCase(),
                request.sku(),
                normalizeAvailability(request.availabilityStatus()),
                request.productUrl(),
                request.customAttributes()));
        if (request.initialQuantity() != null && request.initialQuantity() > 0) {
            var balance = new lk.crm.api.inventory.InventoryBalance(
                    tenantId, product.getId(), null, product.getId() + ":base");
            balance.adjust(request.initialQuantity());
            balances.save(balance);
            movements.save(new lk.crm.api.inventory.InventoryMovement(
                    tenantId,
                    product.getId(),
                    null,
                    request.initialQuantity(),
                    "Initial product stock",
                    "initial:" + product.getId()));
        }
        return product;
    }

    @PatchMapping("/{productId}")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    @Transactional
    public Product update(@PathVariable UUID productId, @Valid @RequestBody ProductRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        Product product = products.findByIdAndTenantId(productId, tenantId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found"));
        product.updateDetails(
                request.name(),
                request.description(),
                request.priceMinor(),
                request.currency().toUpperCase(Locale.ROOT),
                request.sku(),
                normalizeAvailability(request.availabilityStatus()),
                request.productUrl(),
                request.customAttributes());
        Product saved = products.save(product);
        auditEvents.record(
                tenantId,
                "PRODUCT_UPDATED",
                "CATALOG_PRODUCT",
                saved.getId(),
                Map.of(
                        "fields",
                        List.of(
                                "name",
                                "description",
                                "priceMinor",
                                "currency",
                                "sku",
                                "availabilityStatus",
                                "productUrl",
                                "customAttributes")));
        return saved;
    }

    private static String normalizeAvailability(String value) {
        String normalized = value == null || value.isBlank() ? "IN_STOCK" : value.toUpperCase(Locale.ROOT);
        if (!Set.of("IN_STOCK", "OUT_OF_STOCK", "PREORDER", "UNAVAILABLE").contains(normalized)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Unsupported availability status");
        }
        return normalized;
    }
}
