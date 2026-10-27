package lk.crm.api.inventory;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.crm.api.order.OrderItem;

@Service
public class InventoryService {
    private final InventoryBalanceRepository balances;

    public InventoryService(InventoryBalanceRepository balances) { this.balances = balances; }

    @Transactional
    public void reserve(UUID tenantId, List<OrderItem> items) {
        for (OrderItem item : items) {
            InventoryBalance balance = findIfTracked(tenantId, item);
            if (balance != null) {
                try { balance.reserve(item.getQuantity()); }
                catch (IllegalArgumentException e) { throw new IllegalStateException("Insufficient stock for " + item.getSku(), e); }
                balances.save(balance);
            }
        }
    }

    @Transactional
    public void release(UUID tenantId, List<OrderItem> items) {
        for (OrderItem item : items) {
            InventoryBalance balance = findIfTracked(tenantId, item);
            if (balance != null) { balance.release(item.getQuantity()); balances.save(balance); }
        }
    }

    @Transactional
    public void consume(UUID tenantId, List<OrderItem> items) {
        for (OrderItem item : items) {
            InventoryBalance balance = findIfTracked(tenantId, item);
            if (balance != null) { balance.consumeReserved(item.getQuantity()); balances.save(balance); }
        }
    }

    @Transactional
    public void returnToStock(UUID tenantId, List<OrderItem> items) {
        for (OrderItem item : items) {
            InventoryBalance balance = findIfTracked(tenantId, item);
            if (balance != null) { balance.adjust(item.getQuantity()); balances.save(balance); }
        }
    }

    private InventoryBalance findIfTracked(UUID tenantId, OrderItem item) {
        return balances.findWithLockByTenantIdAndStockKey(tenantId, stockKey(item)).orElse(null);
    }

    public static String stockKey(OrderItem item) {
        return item.getProductId() + ":" + (item.getVariantId() == null ? "base" : item.getVariantId());
    }
}
