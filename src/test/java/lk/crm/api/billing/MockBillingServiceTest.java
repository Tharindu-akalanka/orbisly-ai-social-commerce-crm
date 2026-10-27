package lk.crm.api.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MockBillingServiceTest {

    @Test
    void createsAVisibleSimulatedRegistrationInvoice() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice = new BillingInvoice(
                tenantId,
                "REGISTRATION_FEE",
                new BigDecimal("2500.00"),
                "LKR",
                "MOCK"
        );
        when(repository.save(any(BillingInvoice.class))).thenReturn(invoice);

        MockBillingService service = new MockBillingService(false, repository);

        MockBillingService.RegistrationCharge charge = service.createRegistrationCharge(tenantId);

        assertThat(charge.amount()).isEqualByComparingTo("2500.00");
        assertThat(charge.currency()).isEqualTo("LKR");
        assertThat(charge.status()).isEqualTo("SIMULATED_PENDING");
        assertThat(charge.invoiceId()).isEqualTo(invoice.getId());
    }

    @Test
    void simulatesPaymentStateWithoutCallingAProvider() {
        BillingInvoiceRepository repository = Mockito.mock(BillingInvoiceRepository.class);
        UUID tenantId = UUID.randomUUID();
        BillingInvoice invoice = new BillingInvoice(tenantId, "REGISTRATION_FEE", new BigDecimal("2500.00"), "LKR", "MOCK");
        when(repository.findByIdAndTenantId(invoice.getId(), tenantId)).thenReturn(Optional.of(invoice));
        when(repository.save(invoice)).thenReturn(invoice);

        BillingInvoice result = new MockBillingService(false, repository).simulate(tenantId, invoice.getId(), "SIMULATED_PAID");

        assertThat(result.getStatus()).isEqualTo("SIMULATED_PAID");
    }
}
