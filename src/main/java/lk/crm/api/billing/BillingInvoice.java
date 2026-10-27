package lk.crm.api.billing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "billing_invoices")
public class BillingInvoice {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 48)
    private String invoiceNumber;

    @Column(name = "invoice_type", nullable = false, length = 32)
    private String invoiceType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "payment_mode", nullable = false, length = 16)
    private String paymentMode;
    @Column(name = "billing_period", length = 7)
    private String billingPeriod;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected BillingInvoice() {
    }

    public BillingInvoice(UUID tenantId, String invoiceType, BigDecimal amount, String currency, String paymentMode) {
        this(tenantId, invoiceType, amount, currency, paymentMode, null);
    }

    public BillingInvoice(UUID tenantId, String invoiceType, BigDecimal amount, String currency, String paymentMode, String billingPeriod) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.invoiceNumber = "SIM-" + this.id.toString().substring(0, 12).toUpperCase();
        this.invoiceType = invoiceType;
        this.amount = amount;
        this.currency = currency;
        this.status = "SIMULATED_PENDING";
        this.paymentMode = paymentMode;
        this.billingPeriod = billingPeriod;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() { return tenantId; }
    public String getInvoiceType() { return invoiceType; }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getStatus() {
        return status;
    }

    public String getPaymentMode() { return paymentMode; }
    public String getBillingPeriod() { return billingPeriod; }
    public void simulateStatus(String nextStatus) {
        if (!java.util.Set.of("SIMULATED_PAID", "SIMULATED_FAILED", "SIMULATED_REFUNDED").contains(nextStatus))
            throw new IllegalArgumentException("Unsupported simulated payment status");
        if ("SIMULATED_REFUNDED".equals(nextStatus) && !"SIMULATED_PAID".equals(status))
            throw new IllegalStateException("Only a simulated paid invoice can be refunded");
        if ("SIMULATED_REFUNDED".equals(status) && !status.equals(nextStatus))
            throw new IllegalStateException("Simulated invoice status is terminal");
        this.status = nextStatus;
    }
}
