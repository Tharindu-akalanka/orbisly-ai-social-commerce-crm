package lk.crm.api.ai;

import java.util.UUID;

public record AiSourceFact(String category, String factKey, String factValue, String language, UUID productId) {}
