package lk.crm.api.business.learning;

import java.util.List;

public interface LearningAssistant {
    String mode();

    boolean ready();

    Reply respond(String language, List<Turn> history, List<Fact> savedFacts);

    record Turn(String role, String text) {}

    record Fact(String category, String title, String detail) {}

    record Reply(String message, List<Fact> facts, long inputTokens, long outputTokens) {}
}
