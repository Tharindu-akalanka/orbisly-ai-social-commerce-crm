package lk.crm.api.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    List<Product> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Page<Product> findAllByTenantId(UUID tenantId, Pageable pageable);
    List<Product> findTop50ByTenantIdAndNameContainingIgnoreCaseOrderByCreatedAtDesc(UUID tenantId, String name);
}
