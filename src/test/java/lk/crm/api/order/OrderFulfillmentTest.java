package lk.crm.api.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.outbox.OutboxEvent;
import lk.crm.api.outbox.OutboxEventRepository;
import lk.crm.api.tenant.TenantAccessService;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

class OrderFulfillmentTest {
    private static final Instant HANDOFF = Instant.parse("2026-11-04T10:00:00Z");

    @Test
    void dispatchRequiresApprovedPaymentAndRepeatedHandoffDoesNotResetFollowUp() {
        Order order = order();
        assertThrows(IllegalStateException.class, () -> order.dispatch("TRK-1", "Courier", HANDOFF));
        order.submitForPaymentReview();
        order.approvePayment();
        assertNotNull(order.getConfirmedAt());
        assertTrue(order.dispatch("TRK-1", "Courier", HANDOFF));
        assertEquals("HANDED_TO_DELIVERY", order.getStatus());
        assertEquals(HANDOFF.plusSeconds(5 * 86400), order.getDeliveryFollowUpAt());
        assertFalse(order.dispatch("TRK-1", "Courier", HANDOFF.plusSeconds(600)));
        assertEquals(HANDOFF, order.getHandedOverAt());
        assertThrows(IllegalStateException.class, () -> order.dispatch("TRK-2", "Courier", HANDOFF));
    }

    @Test
    void customerNonReceiptCanBeResolvedLaterAndDoesNotChangePayment() {
        Order order = paidOrder();
        order.dispatch("TRK-1", "Courier", HANDOFF);
        assertTrue(order.recordCustomerReceipt(false, HANDOFF.plusSeconds(5 * 86400)));
        assertEquals("NOT_DELIVERED", order.getStatus());
        assertNull(order.getDeliveryFollowUpAt());
        assertFalse(order.recordCustomerReceipt(false, HANDOFF.plusSeconds(6 * 86400)));
        assertTrue(order.recordCustomerReceipt(true, HANDOFF.plusSeconds(7 * 86400)));
        assertEquals("DELIVERED", order.getStatus());
        assertEquals("PAID", order.getPaymentStatus());
        assertFalse(order.recordCustomerReceipt(true, HANDOFF.plusSeconds(8 * 86400)));
        assertThrows(IllegalStateException.class, () -> order.recordCustomerReceipt(false, HANDOFF));
    }

    @Test
    void dispatchIsTenantLockedAndDuplicateRequestsQueueOneNotification() throws Exception {
        var tenants = mock(TenantAccessService.class);
        var orders = mock(OrderRepository.class);
        var items = mock(OrderItemRepository.class);
        var outbox = mock(OutboxEventRepository.class);
        Order order = paidOrder();
        var tenant = order.getTenantId();
        when(tenants.currentTenantId()).thenReturn(tenant);
        when(orders.findForUpdate(order.getId(), tenant)).thenReturn(Optional.of(order));
        when(items.findAllByOrderId(order.getId())).thenReturn(List.of());
        var service = new OrderFulfillmentService(
                tenants,
                orders,
                items,
                outbox,
                mock(AuditEventService.class),
                new ObjectMapper(),
                mock(TenantDatabaseContext.class));
        service.dispatch(order.getId(), "TRK-1", "Courier");
        service.dispatch(order.getId(), "TRK-1", "Courier");
        var event = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outbox, times(1)).save(event.capture());
        assertEquals("ORDER_DISPATCH_NOTIFICATION_REQUESTED", event.getValue().getEventType());
        assertEquals(tenant, event.getValue().getTenantId());
        assertEquals(
                "TRK-1",
                new ObjectMapper()
                        .readTree(event.getValue().getPayload())
                        .path("trackingNumber")
                        .asText());
        when(orders.findForUpdate(order.getId(), tenant)).thenReturn(Optional.empty());
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> service.recordReceipt(order.getId(), true))
                        .getStatusCode()
                        .value());
    }

    @Test
    void followUpPollingUsesTenantContextAndQueuesAnIntentWithoutSendingMessages() {
        var orders = mock(OrderRepository.class);
        var outbox = mock(OutboxEventRepository.class);
        var database = mock(TenantDatabaseContext.class);
        Order order = paidOrder();
        order.dispatch("TRK-1", "Courier", HANDOFF);
        Instant due = HANDOFF.plusSeconds(5 * 86400);
        when(orders.findDueFollowUps(order.getTenantId(), due)).thenReturn(List.of(order));
        var service = new OrderFulfillmentService(
                mock(TenantAccessService.class),
                orders,
                mock(OrderItemRepository.class),
                outbox,
                mock(AuditEventService.class),
                new ObjectMapper(),
                database);
        assertEquals(1, service.queueDueFollowUps(order.getTenantId(), due));
        verify(database).setTenant(order.getTenantId());
        assertEquals(due, order.getDeliveryFollowUpQueuedAt());
        verify(outbox).save(argThat(event -> event.getEventType().equals("ORDER_DELIVERY_FOLLOW_UP_REQUESTED")));
    }

    private static Order order() {
        return new Order(UUID.randomUUID(), UUID.randomUUID(), "LKR", 10000);
    }

    private static Order paidOrder() {
        Order order = order();
        order.submitForPaymentReview();
        order.approvePayment();
        return order;
    }
}
