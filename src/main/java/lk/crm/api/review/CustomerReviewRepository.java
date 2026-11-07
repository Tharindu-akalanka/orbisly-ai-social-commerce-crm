package lk.crm.api.review;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerReviewRepository extends JpaRepository<CustomerReview, UUID> {
    Page<CustomerReview> findAllByTenantId(UUID tenantId, Pageable pageable);

    Page<CustomerReview> findAllByTenantIdAndCustomerId(UUID tenantId, UUID customerId, Pageable pageable);

    Optional<CustomerReview> findByTenantIdAndOrderId(UUID tenantId, UUID orderId);

    @Query(value = """
        SELECT o.id FROM sales_orders o WHERE o.tenant_id = :tenantId AND o.status = 'DELIVERED'
        AND (CAST(:customerId AS UUID) IS NULL OR o.customer_id = CAST(:customerId AS UUID))
        AND NOT EXISTS (SELECT 1 FROM customer_reviews r WHERE r.tenant_id = :tenantId AND r.order_id = o.id)
        ORDER BY o.delivered_at DESC NULLS LAST, o.id DESC LIMIT 50
        """, nativeQuery = true)
    List<UUID> findOrdersAwaitingReview(@Param("tenantId") UUID tenantId, @Param("customerId") UUID customerId);
}
