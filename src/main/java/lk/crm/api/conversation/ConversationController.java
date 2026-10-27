package lk.crm.api.conversation;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lk.crm.api.customer.CustomerRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import lk.crm.api.audit.AuditEventService;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationRepository conversations;
    private final CustomerRepository customers;
    private final TenantAccessService tenantAccess;
    private final ObjectMapper objectMapper;
    private final AuditEventService auditEvents;

    public ConversationController(ConversationRepository conversations, CustomerRepository customers, TenantAccessService tenantAccess,
                                  ObjectMapper objectMapper, AuditEventService auditEvents) {
        this.conversations = conversations; this.customers = customers; this.tenantAccess = tenantAccess;
        this.objectMapper = objectMapper; this.auditEvents = auditEvents;
    }

    @GetMapping
    public List<Conversation> list() {
        return conversations.findAllByTenantIdOrderByCreatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/page")
    public Page<Conversation> page(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "50") int size) {
        return conversations.findAllByTenantId(tenantAccess.currentTenantId(), PageRequest.of(page, Math.max(1, Math.min(size, 100))));
    }

    @GetMapping("/search")
    public List<Conversation> search(@RequestParam(defaultValue = "") String query,
                                     @RequestParam(defaultValue = "") String status,
                                     @RequestParam(defaultValue = "") String channel,
                                     @RequestParam(defaultValue = "100") int limit) {
        return conversations.search(tenantAccess.currentTenantId(),
                query == null ? "" : query.trim().substring(0, Math.min(query.trim().length(), 160)),
                status == null ? "" : status.trim().toUpperCase(java.util.Locale.ROOT),
                channel == null ? "" : channel.trim().toUpperCase(java.util.Locale.ROOT),
                Math.max(1, Math.min(limit, 100)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Conversation create(@Valid @RequestBody ConversationRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        if (!customers.existsByIdAndTenantId(request.customerId(), tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found in this tenant");
        }
        return conversations.save(new Conversation(tenantId, request.customerId(), request.channel()));
    }

    @PatchMapping("/{conversationId}")
    public Conversation updateLabels(@PathVariable UUID conversationId, @Valid @RequestBody ConversationUpdateRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        Conversation conversation = conversations.findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        if (request.labels() == null && request.status() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one field is required");
        String oldStatus = conversation.getStatus();
        try {
            if (request.labels() != null)
                conversation.updateLabels(objectMapper.writeValueAsString(request.labels()));
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Labels could not be encoded", exception);
        }
        if (request.status() != null) {
            try { conversation.updateStatus(request.status().toUpperCase(java.util.Locale.ROOT)); }
            catch (IllegalArgumentException exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage()); }
        }
        Conversation saved = conversations.save(conversation);
        auditEvents.record(tenantId, "CONVERSATION_UPDATED", "CONVERSATION", conversationId,
                "{\"labels\":" + saved.getLabels() + ",\"oldStatus\":\"" + oldStatus
                        + "\",\"newStatus\":\"" + saved.getStatus() + "\"}");
        return saved;
    }
}
