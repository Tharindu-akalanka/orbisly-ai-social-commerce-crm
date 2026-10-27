package lk.crm.api.media;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {
    List<MediaAsset> findAllByTenantIdAndProductIdOrderByCreatedAtDesc(UUID tenantId, UUID productId);
    Optional<MediaAsset> findByIdAndTenantId(UUID id, UUID tenantId);
}
