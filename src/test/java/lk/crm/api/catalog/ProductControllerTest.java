package lk.crm.api.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.Test;

class ProductControllerTest {
    @Test
    void productUpdateIsTenantScopedAndKeepsAuditMetadataFreeOfCatalogValues() {
        UUID tenantId = UUID.randomUUID();
        ProductRepository products = mock(ProductRepository.class);
        TenantAccessService tenantAccess = mock(TenantAccessService.class);
        AuditEventService auditEvents = mock(AuditEventService.class);
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        Product product = new Product(tenantId, "Old", "Description", 1000, "LKR", "SKU-1", "IN_STOCK", null, "{}");
        UUID productId = product.getId();
        when(products.findByIdAndTenantId(productId, tenantId)).thenReturn(Optional.of(product));
        when(products.save(product)).thenReturn(product);
        ProductController controller = new ProductController(
                products,
                tenantAccess,
                auditEvents,
                mock(lk.crm.api.inventory.InventoryBalanceRepository.class),
                mock(lk.crm.api.inventory.InventoryMovementRepository.class));

        Product updated = controller.update(
                productId,
                new ProductRequest("New", "Updated description", 2500, "lkr", "SKU-2", "OUT_OF_STOCK", null, "{}"));

        assertEquals("New", updated.getName());
        assertEquals(2500L, updated.getPriceMinor());
        assertEquals("LKR", updated.getCurrency());
        assertEquals("OUT_OF_STOCK", updated.getAvailabilityStatus());
        verify(products).findByIdAndTenantId(productId, tenantId);
        verify(auditEvents)
                .record(
                        eq(tenantId),
                        eq("PRODUCT_UPDATED"),
                        eq("CATALOG_PRODUCT"),
                        eq(productId),
                        eq(java.util.Map.of(
                                "fields",
                                List.of(
                                        "name",
                                        "description",
                                        "priceMinor",
                                        "currency",
                                        "sku",
                                        "availabilityStatus",
                                        "productUrl",
                                        "customAttributes"))));
    }
}
