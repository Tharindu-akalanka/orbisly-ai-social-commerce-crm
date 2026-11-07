package lk.crm.api.billing;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/billing/invoices")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class BillingController {
    private final BillingInvoiceRepository invoices;
    private final MockBillingService billing;
    private final TenantAccessService tenantAccess;
    private final AuditEventService auditEvents;
    private final BillingInvoiceLineRepository invoiceLines;

    public BillingController(
            BillingInvoiceRepository invoices,
            MockBillingService billing,
            TenantAccessService tenantAccess,
            AuditEventService auditEvents,
            BillingInvoiceLineRepository invoiceLines) {
        this.invoices = invoices;
        this.billing = billing;
        this.tenantAccess = tenantAccess;
        this.auditEvents = auditEvents;
        this.invoiceLines = invoiceLines;
    }

    @GetMapping
    public List<BillingInvoice> list() {
        return invoices.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/{invoiceId}/lines")
    public List<BillingInvoiceLine> lines(@PathVariable UUID invoiceId) {
        if (invoices.findByIdAndTenantId(invoiceId, tenantAccess.currentTenantId())
                .isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
        return invoiceLines.findAllByInvoiceIdOrderByCreatedAtAsc(invoiceId);
    }

    @PostMapping("/monthly")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingInvoice createMonthlyInvoice() {
        UUID tenantId = tenantAccess.currentTenantId();
        BillingInvoice invoice = billing.createMonthlyPlatformInvoice(tenantId);
        auditEvents.record(
                tenantId,
                "MOCK_MONTHLY_INVOICE_CREATED",
                "BILLING_INVOICE",
                invoice.getId(),
                Map.of(
                        "billingPeriod",
                        invoice.getBillingPeriod(),
                        "amount",
                        invoice.getAmount().toString()));
        return invoice;
    }

    /**
     * J-010: Creates the next-cycle composite invoice for the upcoming billing period. The invoice
     * contains the mandatory base plan for next month plus finalized AI usage from this month.
     * Idempotent — calling again for the same period returns the existing invoice.
     */
    @PostMapping("/next-cycle")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingInvoice createNextCycleInvoice() {
        UUID tenantId = tenantAccess.currentTenantId();
        java.time.YearMonth now = java.time.YearMonth.now(java.time.ZoneOffset.UTC);
        String nextPeriod = now.plusMonths(1).toString();
        String previousPeriod = now.toString();
        BillingInvoice invoice = billing.createNextCycleInvoice(tenantId, nextPeriod, previousPeriod);
        auditEvents.record(
                tenantId,
                "MOCK_NEXT_CYCLE_INVOICE_CREATED",
                "BILLING_INVOICE",
                invoice.getId(),
                Map.of(
                        "nextPeriod",
                        nextPeriod,
                        "previousPeriod",
                        previousPeriod,
                        "amount",
                        invoice.getAmount().toString()));
        return invoice;
    }

    @PostMapping("/{invoiceId}/simulate")
    public BillingInvoice simulate(@PathVariable UUID invoiceId, @Valid @RequestBody BillingSimulationRequest request) {
        try {
            var result = billing.simulate(
                    tenantAccess.currentTenantId(),
                    invoiceId,
                    request.status().toUpperCase(),
                    request.providerEventId());
            auditEvents.record(
                    tenantAccess.currentTenantId(),
                    "MOCK_BILLING_EVENT_APPLIED",
                    "BILLING_INVOICE",
                    invoiceId,
                    Map.of("status", result.getStatus()));
            return result;
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }
}
