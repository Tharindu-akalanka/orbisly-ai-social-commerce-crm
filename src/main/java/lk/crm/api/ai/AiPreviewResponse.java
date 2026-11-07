package lk.crm.api.ai;

import java.util.List;
import java.util.UUID;
import lk.crm.api.knowledge.BusinessProductKnowledgeContext;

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
        int sourceFactCount,
        List<AiSourceFact> sourceFacts,
        BusinessProductKnowledgeContext productContext) {}
