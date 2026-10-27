package lk.crm.api.customer;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerRepository customers;
    private final TenantAccessService tenantAccess;

    public CustomerController(CustomerRepository customers, TenantAccessService tenantAccess) {
        this.customers = customers; this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<Customer> list() {
        return customers.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/search")
    public List<Customer> search(@RequestParam("q") String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isBlank()) return List.of();
        UUID tenantId = tenantAccess.currentTenantId();
        return customers.findTop50ByTenantIdAndDisplayNameContainingIgnoreCaseOrTenantIdAndEmailContainingIgnoreCase(
                tenantId, normalized, tenantId, normalized);
    }

    @GetMapping("/page")
    public Page<Customer> page(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "50") int size) {
        return customers.findAllByTenantId(tenantAccess.currentTenantId(), PageRequest.of(page, boundedSize(size)));
    }

    private static int boundedSize(int size) { return Math.max(1, Math.min(size, 100)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Customer create(@Valid @RequestBody CustomerRequest request) {
        return customers.save(new Customer(tenantAccess.currentTenantId(), request.displayName(), request.email(), request.phone(), request.preferredLanguage()));
    }
}
