package lk.crm.api.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    long countByTenantIdAndStatus(UUID tenantId, String status);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Product> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Product> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    Page<Product> findAllByTenantId(UUID tenantId, Pageable pageable);

    List<Product> findTop50ByTenantIdAndNameContainingIgnoreCaseOrderByCreatedAtDesc(UUID tenantId, String name);
}
