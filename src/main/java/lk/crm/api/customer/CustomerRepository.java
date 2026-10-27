package lk.crm.api.customer;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    List<Customer> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Page<Customer> findAllByTenantId(UUID tenantId, Pageable pageable);
    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
    List<Customer> findTop50ByTenantIdAndDisplayNameContainingIgnoreCaseOrTenantIdAndEmailContainingIgnoreCase(
            UUID tenantIdByName, String name, UUID tenantIdByEmail, String email);
}
