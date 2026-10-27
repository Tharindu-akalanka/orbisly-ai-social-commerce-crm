package lk.crm.api.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MessageDeliveryUpdateRequest(@NotBlank @Size(max = 32) String status) { }
