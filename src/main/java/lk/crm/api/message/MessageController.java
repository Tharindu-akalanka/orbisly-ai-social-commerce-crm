package lk.crm.api.message;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/messages")
public class MessageController {
    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public List<MessageResponse> list(@PathVariable UUID conversationId) {
        return messageService.list(conversationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT','SUPPORT_AGENT')")
    public MessageResponse create(@PathVariable UUID conversationId, @Valid @RequestBody MessageRequest request) {
        return messageService.create(conversationId, request);
    }

    @PatchMapping("/{messageId}/delivery-status")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','SALES_AGENT','SUPPORT_AGENT')")
    public MessageResponse updateDeliveryStatus(
            @PathVariable UUID messageId, @Valid @RequestBody MessageDeliveryUpdateRequest request) {
        return messageService.updateDeliveryStatus(messageId, request);
    }
}
