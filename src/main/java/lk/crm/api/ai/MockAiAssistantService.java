package lk.crm.api.ai;

import java.util.List;
import java.util.Locale;
import lk.crm.api.business.BusinessProfile;
import lk.crm.api.business.BusinessProfileRepository;
import lk.crm.api.business.BusinessProfileVersionRepository;
import lk.crm.api.knowledge.BusinessKnowledgeFact;
import lk.crm.api.knowledge.BusinessKnowledgeFactService;
import lk.crm.api.knowledge.BusinessProductKnowledgeContext;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MockAiAssistantService {
    private final TenantAccessService tenantAccessService;
    private final BusinessProfileRepository businessProfileRepository;
    private final BusinessProfileVersionRepository versionRepository;
    private final AiUsageEventRepository usageEvents;
    private final BusinessKnowledgeFactService knowledgeFacts;
    private final AiTenantControlService aiControls;

    public MockAiAssistantService(
            TenantAccessService tenantAccessService,
            BusinessProfileRepository businessProfileRepository,
            BusinessProfileVersionRepository versionRepository,
            AiUsageEventRepository usageEvents,
            BusinessKnowledgeFactService knowledgeFacts,
            AiTenantControlService aiControls) {
        this.tenantAccessService = tenantAccessService;
        this.businessProfileRepository = businessProfileRepository;
        this.versionRepository = versionRepository;
        this.usageEvents = usageEvents;
        this.knowledgeFacts = knowledgeFacts;
        this.aiControls = aiControls;
    }

    @Transactional
    public AiPreviewResponse preview(AiPreviewRequest request) {
        var tenantId = tenantAccessService.currentTenantId();
        BusinessProfile profile =
                businessProfileRepository.findByTenantId(tenantId).orElse(null);
        String language = detectLanguage(request.message(), request.language());
        String businessName =
                profile == null || profile.getBusinessName() == null ? "your business" : profile.getBusinessName();
        String reply = genericReply(language, businessName);
        long inputUnits = Math.max(1, request.message().length());
        aiControls.enforce(tenantId, inputUnits + reply.length());
        String knowledgeVersion = versionRepository
                .findTopByTenantIdOrderByVersionNumberDesc(tenantId)
                .map(version -> "v" + version.getVersionNumber())
                .orElse("none");
        BusinessProductKnowledgeContext productContext = request.productId() == null
                ? null
                : knowledgeFacts.productContext(tenantId, request.productId(), language);
        List<AiSourceFact> sourceFacts = productContext == null
                ? knowledgeFacts.relevant(tenantId, null, language, null, 100).stream()
                        .map(MockAiAssistantService::sourceFact)
                        .toList()
                : productContext.facts().stream()
                        .map(MockAiAssistantService::sourceFact)
                        .toList();
        AiUsageEvent usage = usageEvents.save(new AiUsageEvent(
                tenantId,
                request.conversationId(),
                "MOCK",
                "orbisly-mock-v1",
                inputUnits,
                reply.length(),
                0,
                "LKR",
                "ESTIMATED",
                knowledgeVersion));
        return new AiPreviewResponse(
                "mock",
                language,
                "general_inquiry",
                reply,
                0.50,
                true,
                inputUnits,
                reply.length(),
                0,
                knowledgeVersion,
                usage.getId(),
                sourceFacts.size(),
                sourceFacts,
                productContext);
    }

    private static AiSourceFact sourceFact(BusinessKnowledgeFact fact) {
        return new AiSourceFact(
                fact.getCategory(), fact.getFactKey(), fact.getFactValue(), fact.getLanguage(), fact.getProductId());
    }

    private static AiSourceFact sourceFact(BusinessProductKnowledgeContext.FactContext fact) {
        return new AiSourceFact(fact.category(), fact.factKey(), fact.factValue(), fact.language(), fact.productId());
    }

    static String detectLanguage(String message, String requestedLanguage) {
        if (requestedLanguage != null && !requestedLanguage.isBlank()) {
            String normalized = requestedLanguage.trim().toLowerCase(Locale.ROOT);
            if (normalized.startsWith("si")) return "si";
            if (normalized.startsWith("ta")) return "ta";
            if (normalized.startsWith("en")) return "en";
        }
        for (int i = 0; i < message.length(); i++) {
            Character.UnicodeScript script = Character.UnicodeScript.of(message.charAt(i));
            if (script == Character.UnicodeScript.SINHALA) return "si";
            if (script == Character.UnicodeScript.TAMIL) return "ta";
        }
        return "en";
    }

    private static String genericReply(String language, String businessName) {
        return switch (language) {
            case "si" ->
                "ස්තුතියි. මෙය " + businessName + " සඳහා test-mode AI යෝජනාවකි. යැවීමට පෙර කරුණාකර පරීක්ෂා කරන්න.";
            case "ta" -> "நன்றி. இது " + businessName + " க்கான test-mode AI பரிந்துரை. அனுப்பும் முன் சரிபார்க்கவும்.";
            default ->
                "Thank you. This is a test-mode AI suggestion for " + businessName
                        + ". Please review it before sending.";
        };
    }
}
