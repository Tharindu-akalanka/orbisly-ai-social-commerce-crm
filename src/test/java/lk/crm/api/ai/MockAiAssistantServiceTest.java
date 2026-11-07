package lk.crm.api.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.business.BusinessProfileRepository;
import lk.crm.api.business.BusinessProfileVersionRepository;
import lk.crm.api.knowledge.BusinessKnowledgeFactService;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.Test;

class MockAiAssistantServiceTest {
    @Test
    void detectsSupportedLanguagesWithoutAProviderCall() {
        assertThat(MockAiAssistantService.detectLanguage("ඔබට ස්තුතියි", null)).isEqualTo("si");
        assertThat(MockAiAssistantService.detectLanguage("வணக்கம்", null)).isEqualTo("ta");
        assertThat(MockAiAssistantService.detectLanguage("hello", "si-LK")).isEqualTo("si");
        assertThat(MockAiAssistantService.detectLanguage("hello", null)).isEqualTo("en");
    }

    @Test
    void previewReturnsTenantScopedProductFactsAsExplicitSources() {
        TenantAccessService tenantAccess = mock(TenantAccessService.class);
        BusinessProfileRepository profiles = mock(BusinessProfileRepository.class);
        BusinessProfileVersionRepository versions = mock(BusinessProfileVersionRepository.class);
        AiUsageEventRepository usage = mock(AiUsageEventRepository.class);
        BusinessKnowledgeFactService knowledge = mock(BusinessKnowledgeFactService.class);
        AiTenantControlService controls = mock(AiTenantControlService.class);
        UUID tenantId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        AiUsageEvent event = mock(AiUsageEvent.class);
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
        when(profiles.findByTenantId(tenantId)).thenReturn(Optional.empty());
        when(versions.findTopByTenantIdOrderByVersionNumberDesc(tenantId)).thenReturn(Optional.empty());
        var productContext = mock(lk.crm.api.knowledge.BusinessProductKnowledgeContext.class);
        when(knowledge.productContext(tenantId, productId, "en")).thenReturn(productContext);
        when(productContext.facts())
                .thenReturn(List.of(new lk.crm.api.knowledge.BusinessProductKnowledgeContext.FactContext(
                        productId, "SIZE_CHART", "waist_32", "32 inch", "en")));
        when(usage.save(any(AiUsageEvent.class))).thenReturn(event);
        when(event.getId()).thenReturn(eventId);
        MockAiAssistantService service =
                new MockAiAssistantService(tenantAccess, profiles, versions, usage, knowledge, controls);

        AiPreviewResponse response =
                service.preview(new AiPreviewRequest("What is waist size 32?", "en", null, productId));

        org.assertj.core.api.Assertions.assertThat(response.sourceFactCount()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(response.sourceFacts())
                .containsExactly(new AiSourceFact("SIZE_CHART", "waist_32", "32 inch", "en", productId));
        org.assertj.core.api.Assertions.assertThat(response.productContext()).isSameAs(productContext);
    }
}
