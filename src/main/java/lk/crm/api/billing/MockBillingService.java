package lk.crm.api.billing;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Set;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import lk.crm.api.system.CrmMetrics;
import lk.crm.api.ai.AiUsageFinalizationRepository;

@Service
public class MockBillingService {

    private final boolean liveEnabled;
    private final BillingInvoiceRepository invoiceRepository;
    private final BillingEventRepository eventRepository;
    private final CrmMetrics metrics;
    private final BillingInvoiceLineRepository invoiceLines;
    private final AiUsageFinalizationRepository usageFinalizations;

    public MockBillingService(
            @Value("${crm.payment.live-enabled:false}") boolean liveEnabled,
            BillingInvoiceRepository invoiceRepository,
            BillingEventRepository eventRepository,
            CrmMetrics metrics,
            BillingInvoiceLineRepository invoiceLines,
            AiUsageFinalizationRepository usageFinalizations
    ) {
        this.liveEnabled = liveEnabled;
        this.invoiceRepository = invoiceRepository;
        this.eventRepository = eventRepository;
        this.metrics = metrics;
        this.invoiceLines = invoiceLines; this.usageFinalizations = usageFinalizations;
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

    @Transactional
    public BillingInvoice createMonthlyPlatformInvoice(UUID tenantId) {
        if (liveEnabled) throw new IllegalStateException("Live payment gateway is disabled for this build phase");
        String period = YearMonth.now(ZoneOffset.UTC).toString();
        var existing = invoiceRepository.findByTenantIdAndInvoiceTypeAndBillingPeriod(tenantId, "PLATFORM_MONTHLY", period);
        if (existing.isPresent()) return existing.get();
        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(tenantId, "PLATFORM_MONTHLY",
                new BigDecimal("2000.00"), "LKR", "MOCK", period));
        invoiceLines.save(new BillingInvoiceLine(invoice.getId(), "BASE_SUBSCRIPTION", "Orbisly monthly platform plan", 1, 200000, 200000, "LKR"));
        usageFinalizations.findByTenantIdAndBillingPeriod(tenantId, period).ifPresent(finalization ->
                invoiceLines.save(new BillingInvoiceLine(invoice.getId(), "AI_USAGE", "Finalized AI usage for " + period,
                        finalization.getTotalUnits(), 0, finalization.getCostMinor(), finalization.getCurrency())));
        return invoice;
    }

    @Transactional
    public BillingInvoice simulate(UUID tenantId, UUID invoiceId, String nextStatus, String providerEventId) {
        if (liveEnabled) throw new IllegalStateException("Live payment gateway is disabled for this build phase");
        if (!Set.of("SIMULATED_PAID", "SIMULATED_FAILED", "SIMULATED_REFUNDED").contains(nextStatus)) {
            throw new IllegalArgumentException("Unsupported simulated payment status");
        }
        String eventId = providerEventId == null || providerEventId.isBlank()
                ? "manual-" + UUID.randomUUID() : providerEventId.trim();
        var existingEvent = eventRepository.findByTenantIdAndProviderEventId(tenantId, eventId);
        if (existingEvent.isPresent()) {
            if (!existingEvent.get().getInvoiceId().equals(invoiceId) || !existingEvent.get().getStatus().equals(nextStatus))
                throw new IllegalStateException("Billing event id was already used for a different result");
            metrics.billingEvent(nextStatus, true);
            return invoiceRepository.findByIdAndTenantId(invoiceId, tenantId).orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        }
        BillingInvoice invoice = invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (!"MOCK".equals(invoice.getPaymentMode())) throw new IllegalStateException("Only mock invoices can be simulated");
        invoice.simulateStatus(nextStatus);
        BillingInvoice saved = invoiceRepository.save(invoice);
        eventRepository.save(new BillingEvent(tenantId, invoiceId, eventId, nextStatus));
        metrics.billingEvent(nextStatus, false);
        return saved;
    }

    public BillingInvoice simulate(UUID tenantId, UUID invoiceId, String nextStatus) {
        return simulate(tenantId, invoiceId, nextStatus, null);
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
