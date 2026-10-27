package lk.crm.api.conversation;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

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

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationRepository conversations;
    private final CustomerRepository customers;
    private final TenantAccessService tenantAccess;

    public ConversationController(ConversationRepository conversations, CustomerRepository customers, TenantAccessService tenantAccess) {
        this.conversations = conversations; this.customers = customers; this.tenantAccess = tenantAccess;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Conversation create(@Valid @RequestBody ConversationRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        if (!customers.existsByIdAndTenantId(request.customerId(), tenantId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found in this tenant");
        }
        return conversations.save(new Conversation(tenantId, request.customerId(), request.channel()));
    }
}
