package lk.crm.api.ai;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface AiTenantControlRepository extends JpaRepository<AiTenantControl, UUID> {
    Optional<AiTenantControl> findByTenantId(UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from AiTenantControl c where c.tenantId = :tenantId")
    Optional<AiTenantControl> findByTenantIdForUpdate(@org.springframework.data.repository.query.Param("tenantId") UUID tenantId);
}
