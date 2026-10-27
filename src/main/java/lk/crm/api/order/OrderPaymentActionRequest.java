package lk.crm.api.order;

import jakarta.validation.constraints.Size;

public record OrderPaymentActionRequest(@Size(max = 500) String reason) { }
