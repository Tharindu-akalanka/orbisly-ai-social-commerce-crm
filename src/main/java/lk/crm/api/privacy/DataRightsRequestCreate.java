package lk.crm.api.privacy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record DataRightsRequestCreate(@NotBlank @Size(max = 32) String requestType, @NotBlank @Size(max = 128) String idempotencyKey, @Size(max = 2000) String reason) { }
