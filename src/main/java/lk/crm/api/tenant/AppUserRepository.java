package lk.crm.api.tenant;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    boolean existsByEmailIgnoreCase(String email);
    java.util.Optional<AppUser> findByEmailIgnoreCase(String email);
    java.util.List<AppUser> findAllByTenantIdOrderByCreatedAtAsc(UUID tenantId);
}
