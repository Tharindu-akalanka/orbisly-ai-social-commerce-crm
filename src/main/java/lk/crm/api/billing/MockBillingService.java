package lk.crm.api.billing;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MockBillingService {

    private final boolean liveEnabled;
    private final BillingInvoiceRepository invoiceRepository;

    public MockBillingService(
            @Value("${crm.payment.live-enabled:false}") boolean liveEnabled,
            BillingInvoiceRepository invoiceRepository
    ) {
        this.liveEnabled = liveEnabled;
        this.invoiceRepository = invoiceRepository;
    }

    public RegistrationCharge createRegistrationCharge(UUID tenantId) {
        if (liveEnabled) {
            throw new IllegalStateException("Live payment gateway is disabled for this build phase");
        }
        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(
                tenantId,
                "REGISTRATION_FEE",
                new BigDecimal("2500.00"),
                "LKR",
                "MOCK"
        ));
        return new RegistrationCharge(
                tenantId,
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getAmount(),
                invoice.getCurrency(),
                invoice.getStatus()
        );
    }

    public BillingInvoice simulate(UUID tenantId, UUID invoiceId, String nextStatus) {
        if (liveEnabled) throw new IllegalStateException("Live payment gateway is disabled for this build phase");
        if (!Set.of("SIMULATED_PAID", "SIMULATED_FAILED", "SIMULATED_REFUNDED").contains(nextStatus)) {
            throw new IllegalArgumentException("Unsupported simulated payment status");
        }
        BillingInvoice invoice = invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (!"MOCK".equals(invoice.getPaymentMode())) throw new IllegalStateException("Only mock invoices can be simulated");
        invoice.simulateStatus(nextStatus);
        return invoiceRepository.save(invoice);
    }

    public record RegistrationCharge(
            UUID tenantId,
            UUID invoiceId,
            String invoiceNumber,
            BigDecimal amount,
            String currency,
            String status
    ) {
    }
}
