package lk.crm.api.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderFulfillmentController {
    private final OrderFulfillmentService service;

    public OrderFulfillmentController(OrderFulfillmentService service) {
        this.service = service;
    }

    @GetMapping("/sections")
    public Page<OrderResponse> section(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.page(status, from, to, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public OrderResponse dispatch(@PathVariable UUID id, @Valid @RequestBody DispatchRequest request) {
        return service.dispatch(id, request.trackingNumber(), request.courierName());
    }

    @PostMapping("/{id}/delivery-confirmation")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public OrderResponse receipt(@PathVariable UUID id, @Valid @RequestBody ReceiptRequest request) {
        return service.recordReceipt(id, request.received());
    }

    public record DispatchRequest(
            @NotBlank @Size(max = 160) String trackingNumber,
            @NotBlank @Size(max = 160) String courierName) {}

    public record ReceiptRequest(@NotNull Boolean received) {}
}
