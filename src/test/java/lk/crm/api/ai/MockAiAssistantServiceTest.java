package lk.crm.api.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MockAiAssistantServiceTest {
    @Test
    void detectsSupportedLanguagesWithoutAProviderCall() {
        assertThat(MockAiAssistantService.detectLanguage("ඔබට ස්තුතියි", null)).isEqualTo("si");
        assertThat(MockAiAssistantService.detectLanguage("வணக்கம்", null)).isEqualTo("ta");
        assertThat(MockAiAssistantService.detectLanguage("hello", "si-LK")).isEqualTo("si");
        assertThat(MockAiAssistantService.detectLanguage("hello", null)).isEqualTo("en");
    }
}
