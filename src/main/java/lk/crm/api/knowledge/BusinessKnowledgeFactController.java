package lk.crm.api.knowledge;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/business-knowledge/facts")
public class BusinessKnowledgeFactController {
    private final TenantAccessService tenantAccess;
    private final BusinessKnowledgeFactRepository facts;
    private final BusinessKnowledgeFactService knowledge;

    public BusinessKnowledgeFactController(
            TenantAccessService tenantAccess,
            BusinessKnowledgeFactRepository facts,
            BusinessKnowledgeFactService knowledge) {
        this.tenantAccess = tenantAccess;
        this.facts = facts;
        this.knowledge = knowledge;
    }

    @GetMapping
    public List<BusinessKnowledgeFact> list() {
        return facts.findAllByTenantIdOrderByUpdatedAtDesc(tenantAccess.currentTenantId());
    }

    @GetMapping("/relevant")
    public java.util.List<BusinessKnowledgeFact> relevant(
            @org.springframework.web.bind.annotation.RequestParam(required = false) UUID productId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "en") String language,
            @org.springframework.web.bind.annotation.RequestParam(required = false)
                    @jakarta.validation.constraints.Size(max = 160)
                    String query,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "25") int limit) {
        return knowledge.relevant(tenantAccess.currentTenantId(), productId, language, query, limit);
    }

    @GetMapping("/products/{productId}/context")
    public BusinessProductKnowledgeContext productContext(
            @PathVariable UUID productId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "en") String language) {
        return knowledge.productContext(tenantAccess.currentTenantId(), productId, language);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessKnowledgeFact create(@Valid @RequestBody BusinessKnowledgeFactRequest request) {
        UUID tenantId = tenantAccess.currentTenantId();
        knowledge.validateProduct(tenantId, request.productId());
        return facts.save(new BusinessKnowledgeFact(
                tenantId,
                request.productId(),
                request.category().toUpperCase(Locale.ROOT),
                request.factKey(),
                request.factValue(),
                request.language().toLowerCase(Locale.ROOT)));
    }

    @PostMapping("/{factId}/archive")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessKnowledgeFact archive(@PathVariable UUID factId) {
        BusinessKnowledgeFact fact = facts.findByIdAndTenantId(factId, tenantAccess.currentTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge fact not found"));
        fact.archive();
        return facts.save(fact);
    }
}
