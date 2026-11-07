package lk.crm.api.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.ai.AiUsageFinalizationRepository;
import lk.crm.api.system.CrmMetrics;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MockBillingServiceTest {

    @Test
    void createsAVisibleSimulatedRegistrationInvoice() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice =
                new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        when(repository.save(any(BillingInvoice.class))).thenReturn(invoice);

        MockBillingService service = service(repository, events);

        MockBillingService.RegistrationCharge charge = service.createRegistrationCharge(tenantId);

        assertThat(charge.amount()).isEqualByComparingTo("2500.00");
        assertThat(charge.currency()).isEqualTo("LKR");
        assertThat(charge.status()).isEqualTo("SIMULATED_PENDING");
        assertThat(charge.invoiceId()).isEqualTo(invoice.getId());
    }

    @Test
    void simulatesPaymentStateWithoutCallingAProvider() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice =
                new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        when(repository.findByIdAndTenantId(invoice.getId(), tenantId)).thenReturn(Optional.of(invoice));
        when(repository.save(invoice)).thenReturn(invoice);
        when(events.findByTenantIdAndProviderEventId(tenantId, "manual-event-1"))
                .thenReturn(Optional.empty());

        BillingInvoice result =
                service(repository, events).simulate(tenantId, invoice.getId(), "SIMULATED_PAID", "manual-event-1");

        assertThat(result.getStatus()).isEqualTo("SIMULATED_PAID");
    }

    @Test
    void replaysTheSameProviderEventWithoutApplyingItTwice() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice =
                new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        BillingEvent event = new BillingEvent(tenantId, invoice.getId(), "provider-event-1", "SIMULATED_PAID");
        when(events.findByTenantIdAndProviderEventId(tenantId, "provider-event-1"))
                .thenReturn(Optional.of(event));
        when(repository.findByIdAndTenantId(invoice.getId(), tenantId)).thenReturn(Optional.of(invoice));

        BillingInvoice result =
                service(repository, events).simulate(tenantId, invoice.getId(), "SIMULATED_PAID", "provider-event-1");

        assertThat(result).isSameAs(invoice);
        org.mockito.Mockito.verify(repository, Mockito.never()).save(any(BillingInvoice.class));
        org.mockito.Mockito.verify(events, Mockito.never()).save(any(BillingEvent.class));
    }

    @Test
    void createsOnlyOneMonthlyPlatformInvoiceForTheCurrentPeriod() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        when(repository.findByTenantIdAndInvoiceTypeAndBillingPeriod(
                        Mockito.eq(tenantId), Mockito.eq("PLATFORM_MONTHLY"), Mockito.anyString()))
                .thenReturn(Optional.empty());
        when(repository.save(any(BillingInvoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BillingInvoice first = service(repository, events).createMonthlyPlatformInvoice(tenantId);
        assertThat(first.getAmount()).isEqualByComparingTo("2000.00");
        assertThat(first.getInvoiceType()).isEqualTo("PLATFORM_MONTHLY");
        assertThat(first.getBillingPeriod()).hasSize(7);
    }

    @Test
    void nextCycleInvoiceContainsBasePlanPlusZeroAiUsageWhenNoFinalizationExists() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        BillingInvoiceLineRepository lines = Mockito.mock(BillingInvoiceLineRepository.class);
        lk.crm.api.ai.AiUsageFinalizationRepository finalizations =
                Mockito.mock(lk.crm.api.ai.AiUsageFinalizationRepository.class);
        UUID tenantId = UUID.randomUUID();

        // No existing next-cycle invoice.
        when(repository.findByTenantIdAndInvoiceTypeAndBillingPeriod(
                        Mockito.eq(tenantId), Mockito.eq("NEXT_CYCLE"), Mockito.anyString()))
                .thenReturn(Optional.empty());
        // No AI usage finalization for the previous period.
        when(finalizations.findByTenantIdAndBillingPeriod(Mockito.eq(tenantId), Mockito.anyString()))
                .thenReturn(Optional.empty());
        when(repository.save(any(BillingInvoice.class))).thenAnswer(inv -> inv.getArgument(0));
        when(lines.save(any(BillingInvoiceLine.class))).thenAnswer(inv -> inv.getArgument(0));

        MockBillingService service = new MockBillingService(false, repository, events, metrics(), lines, finalizations);

        BillingInvoice invoice = service.createNextCycleInvoice(tenantId, "2026-11", "2026-10");

        assertThat(invoice.getInvoiceType()).isEqualTo("NEXT_CYCLE");
        assertThat(invoice.getBillingPeriod()).isEqualTo("2026-11");
        // Base plan 2000.00 + zero AI usage = 2000.00
        assertThat(invoice.getAmount()).isEqualByComparingTo("2000.00");
        // Two lines: BASE_SUBSCRIPTION and AI_USAGE (zero).
        Mockito.verify(lines, Mockito.times(2)).save(any(BillingInvoiceLine.class));
    }

    @Test
    void nextCycleInvoiceIsIdempotentForSamePeriod() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        BillingInvoiceLineRepository lines = Mockito.mock(BillingInvoiceLineRepository.class);
        lk.crm.api.ai.AiUsageFinalizationRepository finalizations =
                Mockito.mock(lk.crm.api.ai.AiUsageFinalizationRepository.class);
        UUID tenantId = UUID.randomUUID();

        // Return an existing invoice on the second call.
        BillingInvoice existing = new BillingInvoice(
                tenantId, "NEXT_CYCLE", new java.math.BigDecimal("2000.00"), "LKR", "MOCK", "2026-11");
        when(repository.findByTenantIdAndInvoiceTypeAndBillingPeriod(
                        Mockito.eq(tenantId), Mockito.eq("NEXT_CYCLE"), Mockito.eq("2026-11")))
                .thenReturn(Optional.of(existing));

        MockBillingService service = new MockBillingService(false, repository, events, metrics(), lines, finalizations);
        BillingInvoice result = service.createNextCycleInvoice(tenantId, "2026-11", "2026-10");

        assertThat(result).isSameAs(existing);
        Mockito.verify(repository, Mockito.never()).save(any(BillingInvoice.class));
        Mockito.verify(lines, Mockito.never()).save(any(BillingInvoiceLine.class));
    }

    private static CrmMetrics metrics() {
        return new CrmMetrics(new SimpleMeterRegistry());
    }

    private static MockBillingService service(BillingInvoiceRepository repository, BillingEventRepository events) {
        return new MockBillingService(
                false,
                repository,
                events,
                metrics(),
                Mockito.mock(BillingInvoiceLineRepository.class),
                Mockito.mock(AiUsageFinalizationRepository.class));
    }
}
