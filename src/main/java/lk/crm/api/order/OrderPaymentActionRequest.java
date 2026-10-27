package lk.crm.api.order;

import jakarta.validation.constraints.Size;

public record OrderPaymentActionRequest(@Size(max = 500) String reason,
                                        @Size(max = 255) String paymentReference,
                                        @Size(max = 500) String paymentEvidenceNote) { }
