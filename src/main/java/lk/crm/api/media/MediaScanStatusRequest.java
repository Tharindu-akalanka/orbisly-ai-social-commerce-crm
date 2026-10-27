package lk.crm.api.media;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MediaScanStatusRequest(@NotBlank @Size(max = 32) String status) { }
