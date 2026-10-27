package lk.crm.api.identity;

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
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/customers/{customerId}/channel-identities")
public class CustomerChannelIdentityController {
    private final TenantAccessService tenantAccess;
    private final CustomerRepository customers;
    private final CustomerChannelIdentityRepository identities;

    public CustomerChannelIdentityController(TenantAccessService tenantAccess, CustomerRepository customers,
                                             CustomerChannelIdentityRepository identities) {
        this.tenantAccess = tenantAccess; this.customers = customers; this.identities = identities;
    }

    @GetMapping
    public List<CustomerChannelIdentity> list(@PathVariable UUID customerId) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireCustomer(tenantId, customerId);
        return identities.findAllByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerChannelIdentity create(@PathVariable UUID customerId,
                                          @Valid @RequestBody CustomerChannelIdentityRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        requireCustomer(tenantId, customerId);
        String channel = request.channel().toUpperCase();
        if (identities.findByTenantIdAndChannelAndExternalIdentityId(tenantId, channel, request.externalIdentityId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Channel identity is already linked");
        }
        return identities.save(new CustomerChannelIdentity(tenantId, customerId, channel,
                request.externalIdentityId(), request.displayName()));
    }

    private void requireCustomer(UUID tenantId, UUID customerId) {
        if (!customers.existsByIdAndTenantId(customerId, tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found");
        }
    }
}
