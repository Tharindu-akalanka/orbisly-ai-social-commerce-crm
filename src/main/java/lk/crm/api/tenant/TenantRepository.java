package lk.crm.api.tenant;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {
    java.util.List<Tenant> findAllByStatusOrderByCreatedAtAsc(String status);
}
