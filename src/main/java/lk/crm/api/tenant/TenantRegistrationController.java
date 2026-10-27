package lk.crm.api.tenant;

import java.math.BigDecimal;

import jakarta.validation.Valid;

import lk.crm.api.billing.MockBillingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantRegistrationController {

    private final TenantRepository tenantRepository;
    private final AppUserRepository appUserRepository;
    private final MockBillingService billingService;
    private final PasswordEncoder passwordEncoder;

    public TenantRegistrationController(TenantRepository tenantRepository, AppUserRepository appUserRepository, MockBillingService billingService, PasswordEncoder passwordEncoder) {
        this.tenantRepository = tenantRepository;
        this.appUserRepository = appUserRepository;
        this.billingService = billingService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantRegistrationResponse register(@Valid @RequestBody TenantRegistrationRequest request) {
        if (appUserRepository.existsByEmailIgnoreCase(request.ownerEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Tenant tenant = tenantRepository.save(new Tenant(
                request.businessName(),
                request.currency().toUpperCase()
        ));
        AppUser owner = appUserRepository.save(new AppUser(
                tenant.getId(),
                request.ownerName(),
                request.ownerEmail(),
                passwordEncoder.encode(request.password())
        ));
        MockBillingService.RegistrationCharge charge = billingService.createRegistrationCharge(tenant.getId());

        return new TenantRegistrationResponse(
                tenant.getId(),
                owner.getId(),
                owner.getEmail(),
                tenant.getBusinessName(),
                tenant.getCurrency(),
                charge.invoiceId(),
                charge.invoiceNumber(),
                charge.amount(),
                charge.status(),
                new BigDecimal("2000.00"),
                "mock"
        );
    }
}
