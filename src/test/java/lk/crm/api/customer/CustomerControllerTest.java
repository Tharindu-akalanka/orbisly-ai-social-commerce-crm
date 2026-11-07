package lk.crm.api.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.Test;

class CustomerControllerTest {
    @Test
    void profileUpdateIsTenantScopedAndAuditsFieldNamesWithoutValues() {
        UUID tenantId = UUID.randomUUID();
        CustomerRepository customers = mock(CustomerRepository.class);
        TenantAccessService tenantAccess = mock(TenantAccessService.class);
        AuditEventService auditEvents = mock(AuditEventService.class);
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        Customer customer = new Customer(tenantId, "Old name", "old@example.test", "0710000000", "en");
        UUID customerId = customer.getId();
        when(customers.findByIdAndTenantId(customerId, tenantId)).thenReturn(Optional.of(customer));
        when(customers.save(customer)).thenReturn(customer);
        CustomerController controller = new CustomerController(
                customers, tenantAccess, mock(AppUserRepository.class), new ObjectMapper(), auditEvents);

        Customer updated = controller.update(
                customerId, new CustomerUpdateRequest("New name", "", "0711111111", "si", null, null, null));

        assertEquals("New name", updated.getDisplayName());
        assertNull(updated.getEmail());
        assertEquals("0711111111", updated.getPhone());
        assertEquals("si", updated.getPreferredLanguage());
        verify(customers).findByIdAndTenantId(customerId, tenantId);
        verify(auditEvents)
                .record(
                        eq(tenantId),
                        eq("CUSTOMER_UPDATED"),
                        eq("CUSTOMER"),
                        eq(customerId),
                        eq(java.util.Map.of("fields", List.of("displayName", "email", "phone", "preferredLanguage"))));
    }
}
