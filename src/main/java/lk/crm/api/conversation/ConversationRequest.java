package lk.crm.api.conversation;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConversationRequest(@NotNull UUID customerId, @NotBlank @Size(max = 32) String channel) { }
