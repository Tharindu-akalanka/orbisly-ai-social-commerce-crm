package lk.crm.api.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BusinessProfileControllerTest {
    private BusinessProfileRepository profiles;
    private BusinessProfileVersionRepository versions;
    private AuditEventService auditEvents;
    private BusinessProfileController controller;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        profiles = mock(BusinessProfileRepository.class);
        versions = mock(BusinessProfileVersionRepository.class);
        auditEvents = mock(AuditEventService.class);
        TenantAccessService tenantAccess = mock(TenantAccessService.class);
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        when(profiles.save(any(BusinessProfile.class))).thenAnswer(call -> call.getArgument(0));
        when(versions.save(any(BusinessProfileVersion.class))).thenAnswer(call -> call.getArgument(0));
        when(versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId)).thenReturn(Optional.empty());
        controller = new BusinessProfileController(profiles, tenantAccess, versions, auditEvents, new ObjectMapper());
    }

    @Test
    void createsProfileAndAuditsOnlyVersionedNonSensitiveMetadata() {
        BusinessProfile result = controller.save(new BusinessProfileRequest(
                "Shop", "private business details", "[\"si\",\"ta\"]", "friendly", "private rules", "[]"));

        assertEquals("Shop", result.getBusinessName());
        verify(auditEvents)
                .record(
                        eq(tenantId),
                        eq("BUSINESS_PROFILE_CREATED"),
                        eq("BUSINESS_PROFILE"),
                        eq(result.getId()),
                        eq(Map.of("version", 1, "replyTone", "friendly", "supportedLanguages", List.of("si", "ta"))));
    }

    @Test
    void rollsBackByCreatingVersionAndAuditingSourceVersion() {
        BusinessProfileVersion source =
                new BusinessProfileVersion(tenantId, 3, "Shop", "description", "[\"en\"]", "friendly", "{}", "[]");
        when(versions.findByTenantIdAndVersionNumber(tenantId, 3)).thenReturn(Optional.of(source));
        when(versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId)).thenReturn(Optional.of(source));
        when(profiles.findByTenantId(tenantId)).thenReturn(Optional.empty());

        BusinessProfile result = controller.rollback(3);

        verify(versions).save(argThat(saved -> saved.getVersionNumber() == 4));
        verify(auditEvents)
                .record(
                        eq(tenantId),
                        eq("BUSINESS_PROFILE_ROLLED_BACK"),
                        eq("BUSINESS_PROFILE"),
                        eq(result.getId()),
                        eq(Map.of("sourceVersion", 3, "createdVersion", 4)));
    }
}
