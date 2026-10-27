package lk.crm.api.billing;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BillingInvoiceLineRepository extends JpaRepository<BillingInvoiceLine, UUID> {
    List<BillingInvoiceLine> findAllByInvoiceIdOrderByCreatedAtAsc(UUID invoiceId);
}
