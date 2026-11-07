package lk.crm.api.order;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.catalog.Product;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariant;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.inventory.InventoryService;
import lk.crm.api.outbox.OutboxEvent;
import lk.crm.api.outbox.OutboxEventRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private final TenantAccessService tenantAccess;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OutboxEventRepository outboxEvents;
    private final AuditEventService auditEvents;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;

    public OrderService(
            TenantAccessService tenantAccess,
            CustomerRepository customers,
            ProductRepository products,
            OrderRepository orders,
            OrderItemRepository items,
            OutboxEventRepository outboxEvents,
            AuditEventService auditEvents,
            ProductVariantRepository variants,
            InventoryService inventory) {
        this.tenantAccess = tenantAccess;
        this.customers = customers;
        this.products = products;
        this.orders = orders;
        this.items = items;
        this.outboxEvents = outboxEvents;
        this.auditEvents = auditEvents;
        this.variants = variants;
        this.inventory = inventory;
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        if (!customers.existsByIdAndTenantId(request.customerId(), tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found");
        }
        List<Line> lines = new ArrayList<>();
        String currency = null;
        long subtotal = 0;
        for (OrderRequest.Item requested : request.items()) {
            Product product = products.findById(requested.productId())
                    .filter(item -> item.getTenantId().equals(tenantId)
                            && "ACTIVE".equals(item.getStatus())
                            && !"UNAVAILABLE".equals(item.getAvailabilityStatus())
                            && !"OUT_OF_STOCK".equals(item.getAvailabilityStatus()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
            ProductVariant variant = requested.variantId() == null
                    ? null
                    : variants.findByIdAndTenantId(requested.variantId(), tenantId)
                            .filter(candidate -> candidate.getProductId().equals(product.getId()))
                            .orElseThrow(() ->
                                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Product variant not found"));
            if (variant != null
                    && ("OUT_OF_STOCK".equals(variant.getAvailabilityStatus())
                            || "UNAVAILABLE".equals(variant.getAvailabilityStatus()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Product variant is unavailable");
            }
            if (currency != null && !currency.equalsIgnoreCase(product.getCurrency())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All products must use one currency");
            }
            currency = product.getCurrency().toUpperCase();
            try {
                long unitPrice = variant != null && variant.getPriceMinor() != null
                        ? variant.getPriceMinor()
                        : product.getPriceMinor();
                String sku = variant != null ? variant.getSku() : product.getSku();
                long lineTotal = Math.multiplyExact(unitPrice, requested.quantity());
                subtotal = Math.addExact(subtotal, lineTotal);
                lines.add(new Line(product, variant, unitPrice, sku, requested.quantity(), lineTotal));
            } catch (ArithmeticException overflow) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order total is too large");
            }
        }
        Order order = orders.save(new Order(tenantId, request.customerId(), currency, subtotal));
        List<OrderItem> savedItems = lines.stream()
                .map(line -> items.save(new OrderItem(
                        order.getId(),
                        line.product().getId(),
                        line.variant() == null ? null : line.variant().getId(),
                        line.product().getName(),
                        line.variant() == null ? null : line.variant().getName(),
                        line.sku(),
                        line.unitPrice(),
                        line.quantity(),
                        line.total(),
                        line.product().getCustomAttributes())))
                .toList();
        try {
            inventory.reserve(tenantId, savedItems);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        outboxEvents.save(new OutboxEvent(
                tenantId,
                "ORDER_CREATED",
                "ORDER",
                order.getId(),
                "{\"orderId\":\"" + order.getId() + "\",\"customerId\":\"" + order.getCustomerId() + "\"}"));
        auditEvents.record(
                tenantId, "ORDER_CREATED", "ORDER", order.getId(), Map.of("totalMinor", order.getTotalMinor()));
        return OrderResponse.from(order, savedItems);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list() {
        return orders.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId()).stream()
                .map(order -> OrderResponse.from(order, items.findAllByOrderId(order.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> page(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        UUID tenantId = tenantAccess.currentTenantId();
        return orders.findAllByTenantId(tenantId, PageRequest.of(safePage, safeSize))
                .map(order -> OrderResponse.from(order, items.findAllByOrderId(order.getId())));
    }

    @Transactional
    public OrderResponse submitForPaymentReview(UUID orderId) {
        UUID tenantId = tenantAccess.currentTenantId();
        Order order = orders.findForUpdate(orderId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        try {
            order.submitForPaymentReview();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        Order saved = orders.save(order);
        auditEvents.record(tenantId, "PAYMENT_REVIEW_SUBMITTED", "ORDER", saved.getId(), "{}");
        return OrderResponse.from(saved, items.findAllByOrderId(saved.getId()));
    }

    @Transactional
    public OrderResponse reviewPayment(
            UUID orderId, String action, String reason, String paymentReference, String paymentEvidenceNote) {
        UUID tenantId = tenantAccess.currentTenantId();
        Order order = orders.findForUpdate(orderId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        try {
            if (paymentReference != null || paymentEvidenceNote != null)
                order.recordPaymentEvidence(paymentReference, paymentEvidenceNote);
            switch (action) {
                case "APPROVE" -> {
                    order.approvePayment();
                    inventory.consume(tenantId, items.findAllByOrderId(orderId));
                    auditEvents.record(tenantId, "PAYMENT_APPROVED", "ORDER", orderId, metadata(reason));
                }
                case "REJECT" -> {
                    order.rejectPayment();
                    inventory.release(tenantId, items.findAllByOrderId(orderId));
                    auditEvents.record(tenantId, "PAYMENT_REJECTED", "ORDER", orderId, metadata(reason));
                }
                case "REQUEST_REFUND" -> {
                    order.requestRefund();
                    auditEvents.record(tenantId, "REFUND_REQUESTED", "ORDER", orderId, metadata(reason));
                }
                case "APPROVE_REFUND" -> {
                    order.approveRefund();
                    inventory.returnToStock(tenantId, items.findAllByOrderId(orderId));
                    auditEvents.record(tenantId, "REFUND_APPROVED", "ORDER", orderId, metadata(reason));
                }
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment action");
            }
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
        Order saved = orders.save(order);
        outboxEvents.save(new OutboxEvent(
                tenantId,
                "ORDER_PAYMENT_STATE_CHANGED",
                "ORDER",
                orderId,
                "{\"orderId\":\"" + orderId + "\",\"action\":\"" + action + "\"}"));
        return OrderResponse.from(saved, items.findAllByOrderId(saved.getId()));
    }

    private static Map<String, ?> metadata(String reason) {
        return reason == null || reason.isBlank() ? Map.of() : Map.of("reason", reason);
    }

    private record Line(
            Product product, ProductVariant variant, long unitPrice, String sku, int quantity, long total) {}
}
