package lk.crm.api.order;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID customerId,
        String currency,
        long subtotalMinor,
        long totalMinor,
        String status,
        String paymentStatus,
        String paymentReference,
        String paymentEvidenceNote,
        Instant createdAt,
        List<Item> items,
        Instant confirmedAt,
        String trackingNumber,
        String courierName,
        Instant handedOverAt,
        Instant deliveredAt,
        Instant notDeliveredAt,
        Instant deliveryFollowUpAt,
        Instant deliveryFollowUpQueuedAt) {
    static OrderResponse from(Order order, List<OrderItem> items) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getCurrency(),
                order.getSubtotalMinor(),
                order.getTotalMinor(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getPaymentReference(),
                order.getPaymentEvidenceNote(),
                order.getCreatedAt(),
                items.stream()
                        .map(item -> new Item(
                                item.getProductId(),
                                item.getVariantId(),
                                item.getProductName(),
                                item.getVariantName(),
                                item.getSku(),
                                item.getUnitPriceMinor(),
                                item.getQuantity(),
                                item.getLineTotalMinor()))
                        .toList(),
                order.getConfirmedAt(),
                order.getTrackingNumber(),
                order.getCourierName(),
                order.getHandedOverAt(),
                order.getDeliveredAt(),
                order.getNotDeliveredAt(),
                order.getDeliveryFollowUpAt(),
                order.getDeliveryFollowUpQueuedAt());
    }

    public record Item(
            UUID productId,
            UUID variantId,
            String productName,
            String variantName,
            String sku,
            long unitPriceMinor,
            int quantity,
            long lineTotalMinor) {}
}
