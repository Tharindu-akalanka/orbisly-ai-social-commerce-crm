package lk.crm.api.order;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.outbox.OutboxEvent;
import lk.crm.api.outbox.OutboxEventRepository;
import lk.crm.api.tenant.TenantAccessService;
import lk.crm.api.tenant.TenantDatabaseContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderFulfillmentService {
    private static final Set<String> STATES = Set.of(
            "DRAFT",
            "PAYMENT_REVIEW",
            "PAYMENT_REJECTED",
            "CONFIRMED",
            "HANDED_TO_DELIVERY",
            "DELIVERED",
            "NOT_DELIVERED",
            "REFUNDED");
    private final TenantAccessService tenants;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OutboxEventRepository outbox;
    private final AuditEventService audit;
    private final ObjectMapper json;
    private final TenantDatabaseContext database;

    public OrderFulfillmentService(
            TenantAccessService tenants,
            OrderRepository orders,
            OrderItemRepository items,
            OutboxEventRepository outbox,
            AuditEventService audit,
            ObjectMapper json,
            TenantDatabaseContext database) {
        this.tenants = tenants;
        this.orders = orders;
        this.items = items;
        this.outbox = outbox;
        this.audit = audit;
        this.json = json;
        this.database = database;
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> page(String status, Instant from, Instant to, int page, int size) {
        UUID tenantId = tenants.currentTenantId();
        if (status != null && !STATES.contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order section");
        if (from != null && to != null && !from.isBefore(to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must be before end date");
        String dateField = switch (status == null ? "" : status) {
            case "CONFIRMED" -> "confirmedAt";
            case "HANDED_TO_DELIVERY" -> "handedOverAt";
            case "DELIVERED" -> "deliveredAt";
            case "NOT_DELIVERED" -> "notDeliveredAt";
            default -> "createdAt";
        };
        Specification<Order> filter = (root, query, builder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(builder.equal(root.get("tenantId"), tenantId));
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (from != null) predicates.add(builder.greaterThanOrEqualTo(root.<Instant>get(dateField), from));
            if (to != null) predicates.add(builder.lessThan(root.<Instant>get(dateField), to));
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return orders.findAll(
                        filter,
                        PageRequest.of(
                                Math.max(0, page),
                                Math.min(100, Math.max(1, size)),
                                Sort.by(
                                        Sort.Order.desc(dateField),
                                        Sort.Order.desc("createdAt"),
                                        Sort.Order.desc("id"))))
                .map(order -> OrderResponse.from(order, items.findAllByOrderId(order.getId())));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID id) {
        Order order = orders.findByIdAndTenantId(id, tenants.currentTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return response(order);
    }

    @Transactional
    public OrderResponse dispatch(UUID id, String tracking, String courier) {
        Order order = locked(id);
        try {
            if (order.dispatch(tracking, courier, Instant.now())) {
                orders.save(order);
                event(
                        order,
                        "ORDER_DISPATCH_NOTIFICATION_REQUESTED",
                        Map.of(
                                "trackingNumber",
                                order.getTrackingNumber(),
                                "courierName",
                                order.getCourierName(),
                                "estimatedWorkingDaysMin",
                                3,
                                "estimatedWorkingDaysMax",
                                5));
                audit.record(order.getTenantId(), "ORDER_HANDED_TO_DELIVERY", "ORDER", id, Map.of());
            }
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
        return response(order);
    }

    @Transactional
    public OrderResponse recordReceipt(UUID id, boolean received) {
        Order order = locked(id);
        try {
            if (order.recordCustomerReceipt(received, Instant.now())) {
                orders.save(order);
                event(order, received ? "ORDER_REVIEW_REQUESTED" : "ORDER_NON_DELIVERY_REPORTED", Map.of());
                audit.record(
                        order.getTenantId(),
                        received ? "ORDER_CUSTOMER_RECEIPT_CONFIRMED" : "ORDER_CUSTOMER_NON_RECEIPT_CONFIRMED",
                        "ORDER",
                        id,
                        Map.of("source", "OWNER_RECORDED_CUSTOMER_RESPONSE"));
            }
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        return response(order);
    }

    @Transactional
    public int queueDueFollowUps(UUID tenantId, Instant now) {
        database.setTenant(tenantId);
        var due = orders.findDueFollowUps(tenantId, now);
        for (Order order : due) {
            event(order, "ORDER_DELIVERY_FOLLOW_UP_REQUESTED", Map.of());
            order.markDeliveryFollowUpQueued(now);
            orders.save(order);
        }
        return due.size();
    }

    private Order locked(UUID id) {
        return orders.findForUpdate(id, tenants.currentTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private OrderResponse response(Order order) {
        return OrderResponse.from(order, items.findAllByOrderId(order.getId()));
    }

    private void event(Order order, String type, Map<String, Object> detail) {
        var payload = new java.util.LinkedHashMap<String, Object>(detail);
        payload.put("orderId", order.getId());
        payload.put("customerId", order.getCustomerId());
        try {
            outbox.save(new OutboxEvent(
                    order.getTenantId(), type, "ORDER", order.getId(), json.writeValueAsString(payload)));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to queue order event");
        }
    }
}
