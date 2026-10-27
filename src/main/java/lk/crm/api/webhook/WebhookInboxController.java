package lk.crm.api.webhook;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test/webhooks")
public class WebhookInboxController {
    private final WebhookInboxService service;
    public WebhookInboxController(WebhookInboxService service) { this.service = service; }

    @PostMapping("/{channel}")
    public WebhookInboxResponse accept(@PathVariable String channel, @Valid @RequestBody WebhookInboxRequest request) {
        return service.acceptTestEvent(channel, request);
    }
}
