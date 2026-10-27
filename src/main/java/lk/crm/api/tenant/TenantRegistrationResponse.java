package lk.crm.api.tenant;

import java.math.BigDecimal;
import java.util.UUID;

public record TenantRegistrationResponse(
        UUID tenantId,
        UUID ownerId,
        String ownerEmail,
        String businessName,
        String currency,
        UUID registrationInvoiceId,
        String registrationInvoiceNumber,
        BigDecimal registrationFee,
        String paymentStatus,
        BigDecimal monthlyBaseFee,
        String gatewayMode
) {
}
