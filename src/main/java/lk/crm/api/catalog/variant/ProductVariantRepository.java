package lk.crm.api.catalog.variant;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    List<ProductVariant> findAllByTenantIdAndProductIdOrderByCreatedAtDesc(UUID tenantId, UUID productId);
    boolean existsByTenantIdAndSku(UUID tenantId, String sku);
    Optional<ProductVariant> findByIdAndTenantId(UUID id, UUID tenantId);
}
