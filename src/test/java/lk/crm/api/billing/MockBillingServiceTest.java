package lk.crm.api.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import lk.crm.api.system.CrmMetrics;
import lk.crm.api.ai.AiUsageFinalizationRepository;

class MockBillingServiceTest {

    @Test
    void createsAVisibleSimulatedRegistrationInvoice() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice = new BillingInvoice(
                tenantId,
                "REGISTRATION_FEE",
                new BigDecimal("2500.00"),
                "LKR",
                "MOCK"
        );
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
        BillingInvoice invoice = new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        when(repository.findByIdAndTenantId(invoice.getId(), tenantId)).thenReturn(Optional.of(invoice));
        when(repository.save(invoice)).thenReturn(invoice);
        when(events.findByTenantIdAndProviderEventId(tenantId, "manual-event-1")).thenReturn(Optional.empty());

        BillingInvoice result = service(repository, events).simulate(tenantId, invoice.getId(), "SIMULATED_PAID", "manual-event-1");

        assertThat(result.getStatus()).isEqualTo("SIMULATED_PAID");
    }

    @Test
    void replaysTheSameProviderEventWithoutApplyingItTwice() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice = new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        BillingEvent event = new BillingEvent(tenantId, invoice.getId(), "provider-event-1", "SIMULATED_PAID");
        when(events.findByTenantIdAndProviderEventId(tenantId, "provider-event-1")).thenReturn(Optional.of(event));
        when(repository.findByIdAndTenantId(invoice.getId(), tenantId)).thenReturn(Optional.of(invoice));

        BillingInvoice result = service(repository, events)
                .simulate(tenantId, invoice.getId(), "SIMULATED_PAID", "provider-event-1");

        assertThat(result).isSameAs(invoice);
        org.mockito.Mockito.verify(repository, Mockito.never()).save(any(BillingInvoice.class));
        org.mockito.Mockito.verify(events, Mockito.never()).save(any(BillingEvent.class));
    }

    @Test
    void createsOnlyOneMonthlyPlatformInvoiceForTheCurrentPeriod() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        BillingEventRepository events = Mockito.mock(BillingEventRepository.class);
        UUID tenantId = UUID.randomUUID();
        when(repository.findByTenantIdAndInvoiceTypeAndBillingPeriod(Mockito.eq(tenantId), Mockito.eq("PLATFORM_MONTHLY"), Mockito.anyString()))
                .thenReturn(Optional.empty());
        when(repository.save(any(BillingInvoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BillingInvoice first = service(repository, events).createMonthlyPlatformInvoice(tenantId);
        assertThat(first.getAmount()).isEqualByComparingTo("2000.00");
        assertThat(first.getInvoiceType()).isEqualTo("PLATFORM_MONTHLY");
        assertThat(first.getBillingPeriod()).hasSize(7);
    }
    private static CrmMetrics metrics() { return new CrmMetrics(new SimpleMeterRegistry()); }
    private static MockBillingService service(BillingInvoiceRepository repository, BillingEventRepository events) {
        return new MockBillingService(false, repository, events, metrics(), Mockito.mock(BillingInvoiceLineRepository.class), Mockito.mock(AiUsageFinalizationRepository.class));
    }
}
