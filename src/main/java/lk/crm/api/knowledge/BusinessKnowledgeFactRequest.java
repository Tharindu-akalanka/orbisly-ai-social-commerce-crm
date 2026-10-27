package lk.crm.api.knowledge;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BusinessKnowledgeFactRequest(
        @NotBlank @Size(max = 64) String category,
        @NotBlank @Size(max = 160) String factKey,
        @NotBlank @Size(max = 10000) String factValue,
        @NotBlank @Size(max = 16) String language) { }
