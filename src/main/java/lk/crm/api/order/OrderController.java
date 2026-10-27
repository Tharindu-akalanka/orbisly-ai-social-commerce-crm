package lk.crm.api.order;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;
    public OrderController(OrderService orderService) { this.orderService = orderService; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT')")
    public OrderResponse create(@Valid @RequestBody OrderRequest request) { return orderService.create(request); }
    @GetMapping public List<OrderResponse> list() { return orderService.list(); }
    @GetMapping("/page")
    public Page<OrderResponse> page(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "50") int size) {
        return orderService.page(page, size);
    }
    @PostMapping("/{orderId}/submit-payment-review")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT')")
    public OrderResponse submitForPaymentReview(@PathVariable UUID orderId) { return orderService.submitForPaymentReview(orderId); }

    @PostMapping("/{orderId}/payment-action/{action}")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public OrderResponse paymentAction(@PathVariable UUID orderId, @PathVariable String action,
                                       @Valid @RequestBody OrderPaymentActionRequest request) {
        return orderService.reviewPayment(orderId, action.toUpperCase(), request.reason(), request.paymentReference(), request.paymentEvidenceNote());
    }
}
