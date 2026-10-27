package lk.crm.api.privacy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record DataRightsStatusUpdate(@NotBlank @Size(max = 32) String status, Boolean legalHold) { }
