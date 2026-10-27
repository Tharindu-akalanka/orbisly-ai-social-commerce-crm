package lk.crm.api.ai;

import java.util.UUID;

public record AiPreviewResponse(
        String mode,
        String detectedLanguage,
        String intent,
        String suggestedReply,
        double confidence,
        boolean approvalRequired,
        long estimatedInputUnits,
        long estimatedOutputUnits,
        long estimatedCostMinor,
        String knowledgeVersion,
        UUID usageEventId,
        int sourceFactCount) {
}
