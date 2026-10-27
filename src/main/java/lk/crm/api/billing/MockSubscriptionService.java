package lk.crm.api.billing;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MockSubscriptionService {
    private final TenantSubscriptionRepository subscriptions;
    private final BillingInvoiceRepository invoices;
    public MockSubscriptionService(TenantSubscriptionRepository subscriptions, BillingInvoiceRepository invoices) { this.subscriptions = subscriptions; this.invoices = invoices; }
    @Transactional
    public TenantSubscription activate(UUID tenantId) {
        TenantSubscription existing = subscriptions.findByTenantId(tenantId).orElse(null);
        if (existing != null) return existing;
        BillingInvoice registration = invoices.findTopByTenantIdAndInvoiceTypeOrderByCreatedAtDesc(tenantId, "REGISTRATION_FEE")
                .orElseThrow(() -> new IllegalStateException("Registration invoice not found"));
        if (!"SIMULATED_PAID".equals(registration.getStatus()))
            throw new IllegalStateException("Registration invoice must be simulated as paid first");
        return subscriptions.save(new TenantSubscription(tenantId));
    }
    @Transactional
    public TenantSubscription cancel(UUID tenantId) {
        TenantSubscription subscription = subscriptions.findByTenantId(tenantId).orElseThrow(() -> new IllegalStateException("Subscription not found"));
        subscription.cancel(); return subscriptions.save(subscription);
    }
}
