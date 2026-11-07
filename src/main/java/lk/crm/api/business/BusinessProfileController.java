package lk.crm.api.business;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/business-profile")
public class BusinessProfileController {
    private final BusinessProfileRepository profiles;
    private final TenantAccessService tenantAccess;
    private final BusinessProfileVersionRepository versions;
    private final AuditEventService auditEvents;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public BusinessProfileController(
            BusinessProfileRepository profiles,
            TenantAccessService tenantAccess,
            BusinessProfileVersionRepository versions,
            AuditEventService auditEvents,
            com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.profiles = profiles;
        this.tenantAccess = tenantAccess;
        this.versions = versions;
        this.auditEvents = auditEvents;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public BusinessProfile get() {
        return profiles.findByTenantId(tenantAccess.currentTenantId()).orElseThrow();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessProfile save(@Valid @RequestBody BusinessProfileRequest request) {
        var tenantId = tenantAccess.currentTenantId();
        var previous = profiles.findByTenantId(tenantId);
        BusinessProfile profile = previous.orElseGet(() -> new BusinessProfile(
                tenantId,
                request.businessName(),
                request.description(),
                request.supportedLanguages(),
                request.replyTone(),
                request.customRules(),
                request.enabledActions()));
        profile.update(
                request.businessName(),
                request.description(),
                request.supportedLanguages(),
                request.replyTone(),
                request.customRules(),
                request.enabledActions());
        BusinessProfile saved = profiles.save(profile);
        int nextVersion = versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId)
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);
        versions.save(new BusinessProfileVersion(
                tenantId,
                nextVersion,
                saved.getBusinessName(),
                saved.getDescription(),
                saved.getSupportedLanguages(),
                saved.getReplyTone(),
                saved.getCustomRules(),
                saved.getEnabledActions()));
        auditEvents.record(
                tenantId,
                previous.isPresent() ? "BUSINESS_PROFILE_UPDATED" : "BUSINESS_PROFILE_CREATED",
                "BUSINESS_PROFILE",
                saved.getId(),
                Map.of(
                        "version",
                        nextVersion,
                        "replyTone",
                        saved.getReplyTone(),
                        "supportedLanguages",
                        safeJsonLanguages(saved.getSupportedLanguages())));
        return saved;
    }

    @GetMapping("/versions")
    public List<BusinessProfileVersion> versions() {
        return versions.findAllByTenantIdOrderByVersionNumberDesc(tenantAccess.currentTenantId());
    }

    @PostMapping("/versions/{versionNumber}/rollback")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessProfile rollback(@org.springframework.web.bind.annotation.PathVariable int versionNumber) {
        var tenantId = tenantAccess.currentTenantId();
        BusinessProfileVersion version = versions.findByTenantIdAndVersionNumber(tenantId, versionNumber)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Profile version not found"));
        BusinessProfile profile = profiles.findByTenantId(tenantId)
                .orElseGet(() -> new BusinessProfile(
                        tenantId,
                        version.getBusinessName(),
                        version.getDescription(),
                        version.getSupportedLanguages(),
                        version.getReplyTone(),
                        version.getCustomRules(),
                        version.getEnabledActions()));
        profile.update(
                version.getBusinessName(),
                version.getDescription(),
                version.getSupportedLanguages(),
                version.getReplyTone(),
                version.getCustomRules(),
                version.getEnabledActions());
        BusinessProfile saved = profiles.save(profile);
        int nextVersion = versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId)
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);
        versions.save(new BusinessProfileVersion(
                tenantId,
                nextVersion,
                saved.getBusinessName(),
                saved.getDescription(),
                saved.getSupportedLanguages(),
                saved.getReplyTone(),
                saved.getCustomRules(),
                saved.getEnabledActions()));
        auditEvents.record(
                tenantId,
                "BUSINESS_PROFILE_ROLLED_BACK",
                "BUSINESS_PROFILE",
                saved.getId(),
                Map.of("sourceVersion", versionNumber, "createdVersion", nextVersion));
        return saved;
    }

    private List<String> safeJsonLanguages(String value) {
        if (value == null) return List.of();
        try {
            return objectMapper.readValue(
                    value, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            return List.of();
        }
    }
}
