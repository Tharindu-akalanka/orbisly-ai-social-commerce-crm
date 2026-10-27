package lk.crm.api.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BillingSimulationRequest(@NotBlank String status, @Size(max = 255) String providerEventId) { }
