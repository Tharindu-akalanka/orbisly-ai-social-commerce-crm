package lk.crm.api.billing;

import jakarta.validation.constraints.NotBlank;

public record BillingSimulationRequest(@NotBlank String status) { }
