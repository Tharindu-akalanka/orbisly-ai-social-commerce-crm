package lk.crm.api.catalog;

import java.util.List;

import jakarta.validation.Valid;

import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Set;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class ProductController {
    private final ProductRepository products;
    private final TenantAccessService tenantAccess;

    public ProductController(ProductRepository products, TenantAccessService tenantAccess) {
        this.products = products; this.tenantAccess = tenantAccess;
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
    public Page<Product> page(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "50") int size) {
        return products.findAllByTenantId(tenantAccess.currentTenantId(), PageRequest.of(page, boundedSize(size)));
    }

    private static int boundedSize(int size) { return Math.max(1, Math.min(size, 100)); }

    @PostMapping
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody ProductRequest request) {
        return products.save(new Product(
                tenantAccess.currentTenantId(), request.name(), request.description(), request.priceMinor(),
                request.currency().toUpperCase(), request.sku(), normalizeAvailability(request.availabilityStatus()),
                request.productUrl(), request.customAttributes()
        ));
    }

    private static String normalizeAvailability(String value) {
        String normalized = value == null || value.isBlank() ? "IN_STOCK" : value.toUpperCase(Locale.ROOT);
        if (!Set.of("IN_STOCK", "OUT_OF_STOCK", "PREORDER", "UNAVAILABLE").contains(normalized)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Unsupported availability status");
        }
        return normalized;
    }
}
