package lk.crm.api.inventory;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final TenantAccessService tenantAccess;
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryBalanceRepository balances;
    private final InventoryMovementRepository movements;

    public InventoryController(
            TenantAccessService tenantAccess,
            ProductRepository products,
            ProductVariantRepository variants,
            InventoryBalanceRepository balances,
            InventoryMovementRepository movements) {
        this.tenantAccess = tenantAccess;
        this.products = products;
        this.variants = variants;
        this.balances = balances;
        this.movements = movements;
    }

    @PostMapping("/adjust")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    @Transactional
    public InventoryBalance adjust(@Valid @RequestBody InventoryAdjustmentRequest request) {
        if (request.delta() == 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inventory delta cannot be zero");
        UUID tenantId = tenantAccess.currentTenantId();
        products.findById(request.productId())
                .filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        if (request.variantId() != null)
            variants.findByIdAndTenantId(request.variantId(), tenantId)
                    .filter(variant -> variant.getProductId().equals(request.productId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));
        String stockKey = request.productId() + ":" + (request.variantId() == null ? "base" : request.variantId());
        InventoryBalance balance = balances.findWithLockByTenantIdAndStockKey(tenantId, stockKey)
                .orElseGet(() -> new InventoryBalance(tenantId, request.productId(), request.variantId(), stockKey));
        try {
            balance.adjust(request.delta());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        movements.save(new InventoryMovement(
                tenantId,
                request.productId(),
                request.variantId(),
                request.delta(),
                request.reason(),
                request.referenceId()));
        return balances.save(balance);
    }

    @GetMapping("/movements")
    public List<InventoryMovement> movements(@RequestParam UUID productId) {
        UUID tenantId = tenantAccess.currentTenantId();
        products.findById(productId)
                .filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        return movements.findTop100ByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId);
    }

    @GetMapping("/balances")
    public List<InventoryBalance> balances(@RequestParam(required = false) UUID productId) {
        UUID tenantId = tenantAccess.currentTenantId();
        if (productId == null) return balances.findTop100ByTenantIdOrderByUpdatedAtDesc(tenantId);
        products.findById(productId)
                .filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        return balances.findAllByTenantIdAndProductIdOrderByUpdatedAtDesc(tenantId, productId);
    }
}
