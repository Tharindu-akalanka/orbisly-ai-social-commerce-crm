package lk.crm.api.billing;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/billing/invoices")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class BillingController {
    private final BillingInvoiceRepository invoices;
    private final MockBillingService billing;
    private final TenantAccessService tenantAccess;

    public BillingController(BillingInvoiceRepository invoices, MockBillingService billing, TenantAccessService tenantAccess) {
        this.invoices = invoices; this.billing = billing; this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<BillingInvoice> list() {
        return invoices.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @PostMapping("/{invoiceId}/simulate")
    public BillingInvoice simulate(@PathVariable UUID invoiceId, @Valid @RequestBody BillingSimulationRequest request) {
        try { return billing.simulate(tenantAccess.currentTenantId(), invoiceId, request.status().toUpperCase()); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()); }
        catch (IllegalStateException e) { throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage()); }
    }
}
