package lk.crm.api.review;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.customer.Customer;
import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.order.Order;
import lk.crm.api.order.OrderItemRepository;
import lk.crm.api.order.OrderRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;

class CustomerReviewControllerTest {
    private final UUID tenant = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();
    private final TenantAccessService tenants = mock(TenantAccessService.class);
    private final CustomerReviewRepository reviews = mock(CustomerReviewRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderItemRepository items = mock(OrderItemRepository.class);
    private CustomerReviewController controller;

    @BeforeEach
    void setup() {
        when(tenants.currentTenantId()).thenReturn(tenant);
        controller =
                new CustomerReviewController(tenants, reviews, customers, orders, items, mock(AuditEventService.class));
    }

    @Test
    void reviewUsesTheDeliveredOrdersCustomerAndCannotClaimProviderOrigin() {
        Order order = delivered();
        when(orders.findForUpdate(order.getId(), tenant)).thenReturn(Optional.of(order));
        when(reviews.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(customers.findByIdAndTenantId(customerId, tenant))
                .thenReturn(Optional.of(new Customer(tenant, "Test Customer", null, null, "en")));
        when(items.findAllByOrderId(order.getId())).thenReturn(List.of());
        var result = controller.record(
                new CustomerReviewController.ReviewRequest(order.getId(), 5, "Good quality and arrived safely."));
        assertEquals(customerId, result.customerId());
        assertEquals("OWNER_RECORDED", result.source());
        assertEquals(5, result.rating());
        var captured = ArgumentCaptor.forClass(CustomerReview.class);
        verify(reviews).saveAndFlush(captured.capture());
        assertEquals(tenant, captured.getValue().getTenantId());
    }

    @Test
    void foreignOrderAndForeignCustomerFiltersAreNotFound() {
        UUID foreign = UUID.randomUUID();
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> controller.eligibleOrders(foreign))
                        .getStatusCode()
                        .value());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.record(
                                        new CustomerReviewController.ReviewRequest(foreign, null, "Feedback")))
                        .getStatusCode()
                        .value());
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> controller.list(foreign, 0, 20))
                        .getStatusCode()
                        .value());
        verifyNoInteractions(reviews);
    }

    @Test
    void onlyDeliveredOrdersAndOneReviewPerOrderAreAccepted() {
        Order draft = new Order(tenant, customerId, "LKR", 1000);
        when(orders.findForUpdate(draft.getId(), tenant)).thenReturn(Optional.of(draft));
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.record(
                                        new CustomerReviewController.ReviewRequest(draft.getId(), 4, "Feedback")))
                        .getStatusCode()
                        .value());
        Order delivered = delivered();
        when(orders.findForUpdate(delivered.getId(), tenant)).thenReturn(Optional.of(delivered));
        when(reviews.findByTenantIdAndOrderId(tenant, delivered.getId()))
                .thenReturn(Optional.of(new CustomerReview(tenant, customerId, delivered.getId(), null, "Existing")));
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.record(
                                        new CustomerReviewController.ReviewRequest(delivered.getId(), 4, "Duplicate")))
                        .getStatusCode()
                        .value());
        verify(reviews, never()).saveAndFlush(any());
    }

    @Test
    void optionalRatingsAreValidButOutOfRangeRatingsAndBlankCommentsAreNot() {
        assertNull(new CustomerReview(tenant, customerId, UUID.randomUUID(), null, "Written feedback").getRating());
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerReview(tenant, customerId, UUID.randomUUID(), 6, "Feedback"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerReview(tenant, customerId, UUID.randomUUID(), 5, "   "));
    }

    @Test
    void recordingFeedbackRequiresOwnerOrAdminRole() throws Exception {
        assertEquals(
                "hasAnyRole('TENANT_OWNER','ADMIN')",
                CustomerReviewController.class
                        .getMethod("record", CustomerReviewController.ReviewRequest.class)
                        .getAnnotation(PreAuthorize.class)
                        .value());
    }

    private Order delivered() {
        Order order = new Order(tenant, customerId, "LKR", 1000);
        order.submitForPaymentReview();
        order.approvePayment();
        order.dispatch("QA-REVIEW", "Test courier", Instant.now());
        order.recordCustomerReceipt(true, Instant.now());
        return order;
    }
}
