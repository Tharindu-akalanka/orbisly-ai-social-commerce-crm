package lk.crm.api.customernote;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerNoteRequest(@NotBlank @Size(max = 5000) String content) { }
