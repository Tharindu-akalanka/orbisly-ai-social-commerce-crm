package lk.crm.api.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Page<Order> findAllByTenantId(UUID tenantId, Pageable pageable);
    Optional<Order> findByIdAndTenantId(UUID id, UUID tenantId);
}
