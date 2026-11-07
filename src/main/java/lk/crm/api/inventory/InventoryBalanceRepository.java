package lk.crm.api.inventory;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface InventoryBalanceRepository extends JpaRepository<InventoryBalance, UUID> {
    List<InventoryBalance> findTop100ByTenantIdOrderByUpdatedAtDesc(UUID tenantId);

    List<InventoryBalance> findAllByTenantIdAndProductIdOrderByUpdatedAtDesc(UUID tenantId, UUID productId);

    Optional<InventoryBalance> findByTenantIdAndStockKey(UUID tenantId, String stockKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventoryBalance> findWithLockByTenantIdAndStockKey(UUID tenantId, String stockKey);
}
