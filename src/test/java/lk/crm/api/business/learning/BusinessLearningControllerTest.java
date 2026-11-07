package lk.crm.api.business.learning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.ai.AiTenantControlService;
import lk.crm.api.ai.AiUsageEventRepository;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.knowledge.BusinessKnowledgeFact;
import lk.crm.api.knowledge.BusinessKnowledgeFactRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class BusinessLearningControllerTest {
    private final UUID tenantId = UUID.randomUUID();
    private final TenantAccessService tenants = mock(TenantAccessService.class);
    private final BusinessLearningSessionRepository sessions = mock(BusinessLearningSessionRepository.class);
    private final BusinessKnowledgeFactRepository facts = mock(BusinessKnowledgeFactRepository.class);
    private final LearningAssistant assistant = mock(LearningAssistant.class);
    private final ObjectMapper json = new ObjectMapper();
    private final BusinessLearningSession session = new BusinessLearningSession();
    private BusinessLearningController controller;

    @BeforeEach
    void setup() {
        when(tenants.currentTenantId()).thenReturn(tenantId);
        when(assistant.mode()).thenReturn("GEMINI");
        when(assistant.ready()).thenReturn(true);
        ReflectionTestUtils.setField(session, "tenantId", tenantId);
        session.update("en", "[]", "[]");
        when(sessions.findForUpdate(tenantId)).thenReturn(Optional.of(session));
        when(facts.findAllByTenantIdAndStatusOrderByUpdatedAtDesc(tenantId, "ACTIVE"))
                .thenReturn(List.of());
        when(sessions.saveAndFlush(session)).thenAnswer(invocation -> {
            ReflectionTestUtils.setField(session, "version", session.getVersion() + 1);
            return session;
        });
        controller = new BusinessLearningController(
                tenants,
                sessions,
                facts,
                assistant,
                json,
                mock(AuditEventService.class),
                mock(AiTenantControlService.class),
                mock(AiUsageEventRepository.class),
                "test-model");
    }

    @Test
    void chatPersistsSuggestionsButDoesNotAutomaticallyPublishBusinessKnowledge() {
        when(assistant.respond(eq("si"), anyList(), anyList()))
                .thenReturn(new LearningAssistant.Reply(
                        "තව කියන්න",
                        List.of(new LearningAssistant.Fact("REPLY_STYLE", "සුහද රටාව", "සුහද සිංහල replies දෙන්න")),
                        20,
                        12));
        var state = controller.message(new BusinessLearningController.MessageRequest(0, "සුහද විදිහට කතා කරන්න", "si"));
        assertEquals(1, state.version());
        assertEquals(2, state.transcript().size());
        assertEquals(1, state.pendingFacts().size());
        verify(facts, never()).save(any());
        verify(sessions).ensureSession(tenantId, "si");
    }

    @Test
    void approvingSelectedMemoriesScopesThemToTenantAndPreventsReplay() throws Exception {
        session.update(
                "en",
                "[]",
                json.writeValueAsString(
                        List.of(new LearningAssistant.Fact("REPLY_STYLE", "Tone", "සුහද replies දෙන්න"))));
        var state = controller.remember(new BusinessLearningController.MemoryRequest(0, List.of(0)));
        var captured = ArgumentCaptor.forClass(BusinessKnowledgeFact.class);
        verify(facts).save(captured.capture());
        assertEquals(tenantId, captured.getValue().getTenantId());
        assertEquals("REPLY_STYLE", captured.getValue().getCategory());
        assertEquals("si", captured.getValue().getLanguage());
        assertTrue(state.pendingFacts().isEmpty());
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.remember(new BusinessLearningController.MemoryRequest(0, List.of(0))))
                        .getStatusCode()
                        .value());
        verify(facts, times(1)).save(any());
    }

    @Test
    void staleMessagesDoNotCallPaidProvider() {
        ReflectionTestUtils.setField(session, "version", 2L);
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.message(
                                        new BusinessLearningController.MessageRequest(0, "Hello", "en")))
                        .getStatusCode()
                        .value());
        verify(assistant, never()).respond(anyString(), anyList(), anyList());
    }

    @Test
    void foreignTenantCannotApproveMemoriesAndResetPreservesPublishedFacts() {
        when(sessions.findForUpdate(tenantId)).thenReturn(Optional.empty());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.remember(new BusinessLearningController.MemoryRequest(0, List.of(0))))
                        .getStatusCode()
                        .value());
        verifyNoInteractions(facts);
        when(sessions.findForUpdate(tenantId)).thenReturn(Optional.of(session));
        controller.reset(new BusinessLearningController.VersionRequest(0));
        verifyNoInteractions(facts);
    }
}
