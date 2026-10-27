package lk.crm.api.customernote;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/customers/{customerId}/notes")
public class CustomerNoteController {
    private final TenantAccessService tenantAccess;
    private final CustomerRepository customers;
    private final CustomerNoteRepository notes;

    public CustomerNoteController(TenantAccessService tenantAccess, CustomerRepository customers, CustomerNoteRepository notes) {
        this.tenantAccess = tenantAccess; this.customers = customers; this.notes = notes;
    }

    @GetMapping
    public List<CustomerNote> list(@PathVariable UUID customerId) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireCustomer(tenantId, customerId);
        return notes.findAllByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerNote create(@PathVariable UUID customerId, @Valid @RequestBody CustomerNoteRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireCustomer(tenantId, customerId);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UUID authorId = authentication != null && authentication.getPrincipal() instanceof UUID id ? id : null;
        return notes.save(new CustomerNote(tenantId, customerId, authorId, request.content()));
    }

    private void requireCustomer(UUID tenantId, UUID customerId) {
        if (!customers.existsByIdAndTenantId(customerId, tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found");
        }
    }
}
