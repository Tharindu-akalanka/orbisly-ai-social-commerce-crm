package lk.crm.api.knowledge;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import jakarta.validation.Valid;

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

import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/business-knowledge/facts")
public class BusinessKnowledgeFactController {
    private final TenantAccessService tenantAccess;
    private final BusinessKnowledgeFactRepository facts;

    public BusinessKnowledgeFactController(TenantAccessService tenantAccess, BusinessKnowledgeFactRepository facts) {
        this.tenantAccess = tenantAccess; this.facts = facts;
    }

    @GetMapping
    public List<BusinessKnowledgeFact> list() {
        return facts.findAllByTenantIdOrderByUpdatedAtDesc(tenantAccess.currentTenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessKnowledgeFact create(@Valid @RequestBody BusinessKnowledgeFactRequest request) {
        return facts.save(new BusinessKnowledgeFact(tenantAccess.currentTenantId(),
                request.category().toUpperCase(Locale.ROOT), request.factKey(), request.factValue(),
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
