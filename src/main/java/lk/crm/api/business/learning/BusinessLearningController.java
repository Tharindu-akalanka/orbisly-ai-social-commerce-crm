package lk.crm.api.business.learning;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.ai.AiTenantControlService;
import lk.crm.api.ai.AiUsageEvent;
import lk.crm.api.ai.AiUsageEventRepository;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.knowledge.BusinessKnowledgeFact;
import lk.crm.api.knowledge.BusinessKnowledgeFactRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/business-learning")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class BusinessLearningController {
    private final TenantAccessService tenantAccess;
    private final BusinessLearningSessionRepository sessions;
    private final BusinessKnowledgeFactRepository facts;
    private final LearningAssistant assistant;
    private final ObjectMapper json;
    private final AuditEventService audit;
    private final AiTenantControlService controls;
    private final AiUsageEventRepository usage;
    private final String model;

    public BusinessLearningController(
            TenantAccessService tenantAccess,
            BusinessLearningSessionRepository sessions,
            BusinessKnowledgeFactRepository facts,
            LearningAssistant assistant,
            ObjectMapper json,
            AuditEventService audit,
            AiTenantControlService controls,
            AiUsageEventRepository usage,
            @Value("${crm.ai.gemini.model:gemini-2.5-flash}") String model) {
        this.tenantAccess = tenantAccess;
        this.sessions = sessions;
        this.facts = facts;
        this.assistant = assistant;
        this.json = json;
        this.audit = audit;
        this.controls = controls;
        this.usage = usage;
        this.model = model;
    }

    @GetMapping
    public State get() {
        return state(sessions.findById(tenantAccess.currentTenantId()).orElse(null));
    }

    @PostMapping("/messages")
    @Transactional
    public State message(@Valid @RequestBody MessageRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        sessions.ensureSession(tenantId, request.language());
        BusinessLearningSession session = locked(tenantId, request.version());
        List<LearningAssistant.Turn> history =
                new ArrayList<>(decode(session.getTranscript(), LearningAssistant.Turn.class));
        List<LearningAssistant.Fact> pending =
                new ArrayList<>(decode(session.getPendingFacts(), LearningAssistant.Fact.class));
        if (pending.size() > 6) throw conflict("Review or discard the suggested memories before continuing.");
        if (history.size() >= 40) throw conflict("Start a new learning conversation. Saved memories will be kept.");
        history.add(new LearningAssistant.Turn("user", request.message().trim()));
        List<LearningAssistant.Fact> saved = savedFacts(tenantId);
        String input = encode(Map.of("history", history, "savedFacts", saved));
        if (input.length() > 50000) throw conflict("Start a new learning conversation. Saved memories will be kept.");
        // Upper bound in UTF-8 bytes plus prompt/schema allowance and bounded generated output.
        controls.enforce(
                tenantId,
                "GEMINI".equals(assistant.mode())
                        ? input.getBytes(java.nio.charset.StandardCharsets.UTF_8).length + 12000L
                        : 0);
        LearningAssistant.Reply reply = assistant.respond(request.language(), history, saved);
        history.add(new LearningAssistant.Turn("assistant", reply.message()));
        for (LearningAssistant.Fact fact : reply.facts()) if (!pending.contains(fact)) pending.add(fact);
        session.update(request.language(), encode(history), encode(pending));
        sessions.saveAndFlush(session);
        if ("GEMINI".equals(assistant.mode()))
            usage.save(new AiUsageEvent(
                    tenantId,
                    null,
                    "GEMINI",
                    model,
                    reply.inputTokens(),
                    reply.outputTokens(),
                    0,
                    "LKR",
                    "UNPRICED",
                    "business-learning"));
        audit.record(
                tenantId,
                "BUSINESS_LEARNING_MESSAGE",
                "BUSINESS_LEARNING",
                tenantId,
                Map.of(
                        "mode",
                        assistant.mode(),
                        "suggestedFactCount",
                        reply.facts().size()));
        return state(session);
    }

    @PostMapping("/memories")
    @Transactional
    public State remember(@Valid @RequestBody MemoryRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        BusinessLearningSession session = locked(tenantId, request.version());
        List<LearningAssistant.Fact> pending =
                new ArrayList<>(decode(session.getPendingFacts(), LearningAssistant.Fact.class));
        var selected = new HashSet<>(request.indexes());
        if (selected.size() != request.indexes().size()
                || selected.stream().anyMatch(index -> index < 0 || index >= pending.size()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid memory selection");
        for (int i = 0; i < pending.size(); i++) {
            if (!selected.contains(i)) continue;
            var fact = pending.get(i);
            String factLanguage =
                    fact.detail().codePoints().anyMatch(code -> code >= 0x0D80 && code <= 0x0DFF) ? "si" : "en";
            facts.save(new BusinessKnowledgeFact(
                    tenantId, null, fact.category(), fact.title(), fact.detail(), factLanguage));
        }
        List<LearningAssistant.Fact> remaining = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) if (!selected.contains(i)) remaining.add(pending.get(i));
        session.update(session.getLanguage(), session.getTranscript(), encode(remaining));
        sessions.saveAndFlush(session);
        audit.record(
                tenantId,
                "BUSINESS_MEMORIES_APPROVED",
                "BUSINESS_LEARNING",
                tenantId,
                Map.of("count", selected.size()));
        return state(session);
    }

    @PostMapping("/discard")
    @Transactional
    public State discard(@Valid @RequestBody VersionRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        BusinessLearningSession session = locked(tenantId, request.version());
        session.update(session.getLanguage(), session.getTranscript(), "[]");
        sessions.saveAndFlush(session);
        audit.record(tenantId, "BUSINESS_MEMORY_PROPOSALS_DISCARDED", "BUSINESS_LEARNING", tenantId, Map.of());
        return state(session);
    }

    @PostMapping("/reset")
    @Transactional
    public State reset(@Valid @RequestBody VersionRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        BusinessLearningSession session = locked(tenantId, request.version());
        session.update(session.getLanguage(), "[]", "[]");
        sessions.saveAndFlush(session);
        audit.record(tenantId, "BUSINESS_LEARNING_RESTARTED", "BUSINESS_LEARNING", tenantId, Map.of());
        return state(session);
    }

    private BusinessLearningSession locked(UUID tenantId, long version) {
        BusinessLearningSession session = sessions.findForUpdate(tenantId)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Learning conversation not found"));
        if (session.getVersion() != version) throw conflict("The conversation changed. Reload it before trying again.");
        return session;
    }

    private List<LearningAssistant.Fact> savedFacts(UUID tenantId) {
        return facts.findAllByTenantIdAndStatusOrderByUpdatedAtDesc(tenantId, "ACTIVE").stream()
                .filter(fact -> fact.getProductId() == null)
                .limit(30)
                .map(fact -> new LearningAssistant.Fact(fact.getCategory(), fact.getFactKey(), fact.getFactValue()))
                .toList();
    }

    private State state(BusinessLearningSession session) {
        return new State(
                assistant.mode(),
                assistant.ready(),
                session == null ? 0 : session.getVersion(),
                session == null ? List.of() : decode(session.getTranscript(), LearningAssistant.Turn.class),
                session == null ? List.of() : decode(session.getPendingFacts(), LearningAssistant.Fact.class));
    }

    private <T> List<T> decode(String value, Class<T> type) {
        try {
            return json.readValue(value, json.getTypeFactory().constructCollectionType(List.class, type));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Invalid learning session data");
        }
    }

    private String encode(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to save learning conversation");
        }
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    public record MessageRequest(
            @Min(0) long version,
            @NotBlank @Size(max = 4000) String message,
            @NotBlank @Pattern(regexp = "en|si") String language) {}

    public record MemoryRequest(
            @Min(0) long version, @NotEmpty @Size(max = 12) List<@NotNull @Min(0) @Max(11) Integer> indexes) {}

    public record VersionRequest(@Min(0) long version) {}

    public record State(
            String mode,
            boolean ready,
            long version,
            List<LearningAssistant.Turn> transcript,
            List<LearningAssistant.Fact> pendingFacts) {}
}
