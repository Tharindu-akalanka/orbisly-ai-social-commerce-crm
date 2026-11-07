package lk.crm.api.review;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.order.Order;
import lk.crm.api.order.OrderItemRepository;
import lk.crm.api.order.OrderRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/customer-reviews")
public class CustomerReviewController {
    private final TenantAccessService tenants;
    private final CustomerReviewRepository reviews;
    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final AuditEventService audit;

    public CustomerReviewController(
            TenantAccessService tenants,
            CustomerReviewRepository reviews,
            CustomerRepository customers,
            OrderRepository orders,
            OrderItemRepository items,
            AuditEventService audit) {
        this.tenants = tenants;
        this.reviews = reviews;
        this.customers = customers;
        this.orders = orders;
        this.items = items;
        this.audit = audit;
    }

    @GetMapping
    public Page<ReviewResponse> list(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID tenantId = tenants.currentTenantId();
        if (customerId != null && !customers.existsByIdAndTenantId(customerId, tenantId)) throw notFound("Customer");
        var paging = PageRequest.of(
                Math.max(0, page),
                Math.max(1, Math.min(100, size)),
                Sort.by(Sort.Order.desc("recordedAt"), Sort.Order.desc("id")));
        return (customerId == null
                        ? reviews.findAllByTenantId(tenantId, paging)
                        : reviews.findAllByTenantIdAndCustomerId(tenantId, customerId, paging))
                .map(this::response);
    }

    @GetMapping("/eligible-orders")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public List<EligibleOrder> eligibleOrders(@RequestParam(required = false) UUID customerId) {
        UUID tenantId = tenants.currentTenantId();
        if (customerId != null && !customers.existsByIdAndTenantId(customerId, tenantId)) throw notFound("Customer");
        return reviews.findOrdersAwaitingReview(tenantId, customerId).stream()
                .map(id -> orders.findByIdAndTenantId(id, tenantId).orElseThrow(() -> notFound("Order")))
                .map(order -> new EligibleOrder(
                        order.getId(),
                        order.getCustomerId(),
                        customerName(order.getTenantId(), order.getCustomerId()),
                        productNames(order.getId())))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    @Transactional
    public ReviewResponse record(@Valid @RequestBody ReviewRequest request) {
        UUID tenantId = tenants.currentTenantId();
        // The order determines customer identity; callers cannot attach feedback to another customer.
        Order order = orders.findForUpdate(request.orderId(), tenantId).orElseThrow(() -> notFound("Order"));
        if (!"DELIVERED".equals(order.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a delivered order can receive a review");
        if (reviews.findByTenantIdAndOrderId(tenantId, order.getId()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Feedback is already recorded for this order");
        CustomerReview saved = reviews.saveAndFlush(new CustomerReview(
                tenantId, order.getCustomerId(), order.getId(), request.rating(), request.comment()));
        audit.record(
                tenantId,
                "CUSTOMER_REVIEW_RECORDED",
                "CUSTOMER_REVIEW",
                saved.getId(),
                Map.of("orderId", order.getId(), "source", "OWNER_RECORDED"));
        return response(saved);
    }

    private ReviewResponse response(CustomerReview review) {
        return new ReviewResponse(
                review.getId(),
                review.getCustomerId(),
                customerName(review.getTenantId(), review.getCustomerId()),
                review.getOrderId(),
                productNames(review.getOrderId()),
                review.getRating(),
                review.getComment(),
                review.getSource(),
                review.getRecordedAt());
    }

    private String customerName(UUID tenantId, UUID id) {
        return customers
                .findByIdAndTenantId(id, tenantId)
                .map(customer -> customer.getDisplayName())
                .orElse("");
    }

    private List<String> productNames(UUID orderId) {
        return items.findAllByOrderId(orderId).stream()
                .map(item -> item.getProductName())
                .toList();
    }

    private static ResponseStatusException notFound(String entity) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, entity + " not found");
    }

    public record ReviewRequest(
            @NotNull UUID orderId,
            @Min(1) @Max(5) Integer rating,
            @NotBlank @Size(max = 4000) String comment) {}

    public record ReviewResponse(
            UUID id,
            UUID customerId,
            String customerName,
            UUID orderId,
            List<String> products,
            Integer rating,
            String comment,
            String source,
            Instant recordedAt) {}

    public record EligibleOrder(UUID id, UUID customerId, String customerName, List<String> products) {}
}
