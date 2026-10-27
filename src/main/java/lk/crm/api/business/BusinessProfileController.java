package lk.crm.api.business;

import lk.crm.api.tenant.TenantAccessService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

@RestController
@RequestMapping("/api/v1/business-profile")
public class BusinessProfileController {
    private final BusinessProfileRepository profiles;
    private final TenantAccessService tenantAccess;
    private final BusinessProfileVersionRepository versions;

    public BusinessProfileController(BusinessProfileRepository profiles, TenantAccessService tenantAccess,
                                     BusinessProfileVersionRepository versions) {
        this.profiles = profiles; this.tenantAccess = tenantAccess; this.versions = versions;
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
        BusinessProfile profile = profiles.findByTenantId(tenantId).orElseGet(() -> new BusinessProfile(
                tenantId, request.businessName(), request.description(), request.supportedLanguages(),
                request.replyTone(), request.customRules(), request.enabledActions()));
        profile.update(request.businessName(), request.description(), request.supportedLanguages(), request.replyTone(),
                request.customRules(), request.enabledActions());
        BusinessProfile saved = profiles.save(profile);
        int nextVersion = versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId).map(v -> v.getVersionNumber() + 1).orElse(1);
        versions.save(new BusinessProfileVersion(tenantId, nextVersion, saved.getBusinessName(), saved.getDescription(),
                saved.getSupportedLanguages(), saved.getReplyTone(), saved.getCustomRules(), saved.getEnabledActions()));
        return saved;
    }

    @GetMapping("/versions")
    public List<BusinessProfileVersion> versions() { return versions.findAllByTenantIdOrderByVersionNumberDesc(tenantAccess.currentTenantId()); }

    @PostMapping("/versions/{versionNumber}/rollback")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
    public BusinessProfile rollback(@org.springframework.web.bind.annotation.PathVariable int versionNumber) {
        var tenantId = tenantAccess.currentTenantId();
        BusinessProfileVersion version = versions.findByTenantIdAndVersionNumber(tenantId, versionNumber)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Profile version not found"));
        BusinessProfile profile = profiles.findByTenantId(tenantId).orElseGet(() -> new BusinessProfile(tenantId,
                version.getBusinessName(), version.getDescription(), version.getSupportedLanguages(), version.getReplyTone(),
                version.getCustomRules(), version.getEnabledActions()));
        profile.update(version.getBusinessName(), version.getDescription(), version.getSupportedLanguages(), version.getReplyTone(),
                version.getCustomRules(), version.getEnabledActions());
        BusinessProfile saved = profiles.save(profile);
        int nextVersion = versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId).map(v -> v.getVersionNumber() + 1).orElse(1);
        versions.save(new BusinessProfileVersion(tenantId, nextVersion, saved.getBusinessName(), saved.getDescription(),
                saved.getSupportedLanguages(), saved.getReplyTone(), saved.getCustomRules(), saved.getEnabledActions()));
        return saved;
    }
}
