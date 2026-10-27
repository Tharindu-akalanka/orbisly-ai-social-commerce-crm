package lk.crm.api.conversation;

import java.util.List;

import jakarta.validation.constraints.Size;

public record ConversationUpdateRequest(
        @Size(max = 20) List<@Size(max = 64) String> labels,
        @Size(max = 32) String status) { }
