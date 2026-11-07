package lk.crm.api.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.catalog.Product;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.Test;

class InventoryControllerTest {
    @Test
    void productBalanceLookupIsNotTruncatedByOtherProducts() {
        UUID tenant = UUID.randomUUID();
        Product product = new Product(tenant, "Notebook", "", 10000, "LKR", "NB", "IN_STOCK", null, "{}");
        var products = mock(ProductRepository.class);
        var balances = mock(InventoryBalanceRepository.class);
        var tenants = mock(TenantAccessService.class);
        when(tenants.currentTenantId()).thenReturn(tenant);
        when(products.findById(product.getId())).thenReturn(Optional.of(product));
        var balance = new InventoryBalance(tenant, product.getId(), null, product.getId() + ":base");
        when(balances.findAllByTenantIdAndProductIdOrderByUpdatedAtDesc(tenant, product.getId()))
                .thenReturn(List.of(balance));
        var controller = new InventoryController(
                tenants,
                products,
                mock(ProductVariantRepository.class),
                balances,
                mock(InventoryMovementRepository.class));
        assertEquals(List.of(balance), controller.balances(product.getId()));
        verify(balances, never()).findTop100ByTenantIdOrderByUpdatedAtDesc(any());
    }

    @Test
    void adjustmentsLockExistingStockBeforeChangingIt() {
        UUID tenant = UUID.randomUUID();
        Product product = new Product(tenant, "Notebook", "", 10000, "LKR", "NB", "IN_STOCK", null, "{}");
        var products = mock(ProductRepository.class);
        var balances = mock(InventoryBalanceRepository.class);
        var tenants = mock(TenantAccessService.class);
        when(tenants.currentTenantId()).thenReturn(tenant);
        when(products.findById(product.getId())).thenReturn(Optional.of(product));
        String key = product.getId() + ":base";
        var balance = new InventoryBalance(tenant, product.getId(), null, key);
        balance.adjust(10);
        when(balances.findWithLockByTenantIdAndStockKey(tenant, key)).thenReturn(Optional.of(balance));
        when(balances.save(balance)).thenReturn(balance);
        var controller = new InventoryController(
                tenants,
                products,
                mock(ProductVariantRepository.class),
                balances,
                mock(InventoryMovementRepository.class));
        assertEquals(
                15,
                controller
                        .adjust(new InventoryAdjustmentRequest(product.getId(), null, 5, "Received stock", "QA-1"))
                        .getAvailable());
        verify(balances).findWithLockByTenantIdAndStockKey(tenant, key);
    }
}
