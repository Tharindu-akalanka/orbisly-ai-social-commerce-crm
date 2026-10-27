package lk.crm.api.privacy;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DataRightsRequestRepository extends JpaRepository<DataRightsRequest, UUID> {
    List<DataRightsRequest> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Optional<DataRightsRequest> findByIdAndTenantId(UUID id, UUID tenantId);
    Optional<DataRightsRequest> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);
}
