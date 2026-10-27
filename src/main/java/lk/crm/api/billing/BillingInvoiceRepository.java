package lk.crm.api.billing;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingInvoiceRepository extends JpaRepository<BillingInvoice, UUID> {
    List<BillingInvoice> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);
    Optional<BillingInvoice> findByIdAndTenantId(UUID id, UUID tenantId);
    Optional<BillingInvoice> findByTenantIdAndInvoiceTypeAndBillingPeriod(UUID tenantId, String invoiceType, String billingPeriod);
    Optional<BillingInvoice> findTopByTenantIdAndInvoiceTypeOrderByCreatedAtDesc(UUID tenantId, String invoiceType);
}
