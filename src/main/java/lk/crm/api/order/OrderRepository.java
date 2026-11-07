package lk.crm.api.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository
        extends JpaRepository<Order, UUID>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Order> {
    List<Order> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    Page<Order> findAllByTenantId(UUID tenantId, Pageable pageable);

    Optional<Order> findByIdAndTenantId(UUID id, UUID tenantId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select o from Order o where o.id = :id and o.tenantId = :tenantId")
    Optional<Order> findForUpdate(
            @org.springframework.data.repository.query.Param("id") UUID id,
            @org.springframework.data.repository.query.Param("tenantId") UUID tenantId);

    @org.springframework.data.jpa.repository.Query(value = """
        SELECT * FROM sales_orders WHERE tenant_id = :tenantId AND status = 'HANDED_TO_DELIVERY'
        AND delivery_follow_up_at <= :now AND delivery_follow_up_queued_at IS NULL
        ORDER BY delivery_follow_up_at LIMIT 50 FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<Order> findDueFollowUps(
            @org.springframework.data.repository.query.Param("tenantId") UUID tenantId,
            @org.springframework.data.repository.query.Param("now") java.time.Instant now);
}
