package lk.crm.api.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class OrderTest {
    @Test
    void draftCanBeSubmittedExactlyOnceForPaymentReview() {
        Order order = new Order(UUID.randomUUID(), UUID.randomUUID(), "LKR", 2500);

        order.submitForPaymentReview();

        assertThat(order.getStatus()).isEqualTo("PAYMENT_REVIEW");
        assertThat(order.getPaymentStatus()).isEqualTo("PENDING_REVIEW");
        assertThatThrownBy(order::submitForPaymentReview)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only draft orders");
    }

    @Test
    void paymentReviewStateMachineRequiresValidSequence() {
        Order order = new Order(UUID.randomUUID(), UUID.randomUUID(), "LKR", 2500);
        order.submitForPaymentReview();
        order.approvePayment();
        order.requestRefund();
        order.approveRefund();

        assertThat(order.getStatus()).isEqualTo("REFUNDED");
        assertThat(order.getPaymentStatus()).isEqualTo("REFUNDED");
        assertThatThrownBy(order::approvePayment).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void paymentEvidenceStoresReferenceButRejectsRawCardNumber() {
        Order order = new Order(UUID.randomUUID(), UUID.randomUUID(), "LKR", 2500);
        order.recordPaymentEvidence("mock-event-123", "Receipt reviewed by owner");
        assertThat(order.getPaymentReference()).isEqualTo("mock-event-123");
        assertThat(order.getPaymentEvidenceNote()).isEqualTo("Receipt reviewed by owner");
        assertThatThrownBy(() -> order.recordPaymentEvidence("4111 1111 1111 1111", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
