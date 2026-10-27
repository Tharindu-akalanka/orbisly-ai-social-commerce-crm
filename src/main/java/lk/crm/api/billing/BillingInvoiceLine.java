package lk.crm.api.billing;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "billing_invoice_lines")
public class BillingInvoiceLine {
    @Id private UUID id;
    @Column(name = "invoice_id", nullable = false) private UUID invoiceId;
    @Column(name = "line_type", nullable = false, length = 32) private String lineType;
    @Column(nullable = false, length = 255) private String description;
    @Column(nullable = false) private long quantity;
    @Column(name = "unit_amount_minor", nullable = false) private long unitAmountMinor;
    @Column(name = "amount_minor", nullable = false) private long amountMinor;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected BillingInvoiceLine() { }
    public BillingInvoiceLine(UUID invoiceId, String lineType, String description, long quantity, long unitAmountMinor, long amountMinor, String currency) {
        this.id = UUID.randomUUID(); this.invoiceId = invoiceId; this.lineType = lineType; this.description = description;
        this.quantity = quantity; this.unitAmountMinor = unitAmountMinor; this.amountMinor = amountMinor; this.currency = currency; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getInvoiceId() { return invoiceId; }
    public String getLineType() { return lineType; }
    public String getDescription() { return description; }
    public long getQuantity() { return quantity; }
    public long getUnitAmountMinor() { return unitAmountMinor; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
}
