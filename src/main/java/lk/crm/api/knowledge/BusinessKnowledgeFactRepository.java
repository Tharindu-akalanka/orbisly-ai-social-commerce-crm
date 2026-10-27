package lk.crm.api.knowledge;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessKnowledgeFactRepository extends JpaRepository<BusinessKnowledgeFact, UUID> {
    List<BusinessKnowledgeFact> findAllByTenantIdOrderByUpdatedAtDesc(UUID tenantId);
    Optional<BusinessKnowledgeFact> findByIdAndTenantId(UUID id, UUID tenantId);
    List<BusinessKnowledgeFact> findAllByTenantIdAndStatusOrderByUpdatedAtDesc(UUID tenantId, String status);
}
