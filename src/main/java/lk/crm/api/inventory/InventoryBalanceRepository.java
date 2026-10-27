package lk.crm.api.inventory;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface InventoryBalanceRepository extends JpaRepository<InventoryBalance, UUID> {
    Optional<InventoryBalance> findByTenantIdAndStockKey(UUID tenantId, String stockKey);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventoryBalance> findWithLockByTenantIdAndStockKey(UUID tenantId, String stockKey);
}
