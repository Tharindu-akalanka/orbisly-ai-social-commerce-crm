package lk.crm.api.ai;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AiTenantControlRepository extends JpaRepository<AiTenantControl, UUID> {
    Optional<AiTenantControl> findByTenantId(UUID tenantId);
}
