package lk.crm.api.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.AppUserRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerRepository customers;
    private final TenantAccessService tenantAccess;
    private final AppUserRepository users;
    private final ObjectMapper objectMapper;
    private final AuditEventService auditEvents;

    public CustomerController(
            CustomerRepository customers,
            TenantAccessService tenantAccess,
            AppUserRepository users,
            ObjectMapper objectMapper,
            AuditEventService auditEvents) {
        this.customers = customers;
        this.tenantAccess = tenantAccess;
        this.users = users;
        this.objectMapper = objectMapper;
        this.auditEvents = auditEvents;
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
    public Page<Customer> page(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return customers.findAllByTenantId(tenantAccess.currentTenantId(), PageRequest.of(page, boundedSize(size)));
    }

    private static int boundedSize(int size) {
        return Math.max(1, Math.min(size, 100));
    }

    @PatchMapping("/{customerId}")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT','SUPPORT_AGENT')")
    @Transactional
    public Customer update(@PathVariable java.util.UUID customerId, @Valid @RequestBody CustomerUpdateRequest request) {
        java.util.UUID tenantId = tenantAccess.currentTenantId();
        Customer customer = customers
                .findByIdAndTenantId(customerId, tenantId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        if (request.assignedUserId() != null
                && users.findById(request.assignedUserId())
                        .filter(user -> user.getTenantId().equals(tenantId))
                        .isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Assigned user is not in this tenant");
        }
        try {
            customer.updateProfile(
                    request.displayName(), request.email(), request.phone(), request.preferredLanguage());
            if (request.tags() != null || request.assignedUserId() != null) {
                String tags =
                        request.tags() == null ? customer.getTags() : objectMapper.writeValueAsString(request.tags());
                UUID assignedUserId =
                        request.assignedUserId() == null ? customer.getAssignedUserId() : request.assignedUserId();
                customer.updateOrganization(tags, assignedUserId);
            }
            if (request.communicationPreferences() != null) {
                customer.updateCommunicationPreferences(
                        objectMapper.writeValueAsString(request.communicationPreferences()));
            }
            Customer saved = customers.save(customer);
            List<String> changedFields = new ArrayList<>();
            if (request.displayName() != null) changedFields.add("displayName");
            if (request.email() != null) changedFields.add("email");
            if (request.phone() != null) changedFields.add("phone");
            if (request.preferredLanguage() != null) changedFields.add("preferredLanguage");
            if (request.tags() != null) changedFields.add("tags");
            if (request.assignedUserId() != null) changedFields.add("assignedUserId");
            if (request.communicationPreferences() != null) changedFields.add("communicationPreferences");
            auditEvents.record(
                    tenantId, "CUSTOMER_UPDATED", "CUSTOMER", saved.getId(), Map.of("fields", changedFields));
            return saved;
        } catch (java.io.IOException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid customer tags");
        }
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT','SUPPORT_AGENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public Customer create(@Valid @RequestBody CustomerRequest request) {
        return customers.save(new Customer(
                tenantAccess.currentTenantId(),
                request.displayName(),
                request.email(),
                request.phone(),
                request.preferredLanguage()));
    }
}
