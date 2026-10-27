package lk.crm.api.customer;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerUpdateRequest(
        @Size(max = 20) List<@NotBlank @Size(max = 32) String> tags,
        UUID assignedUserId) { }
