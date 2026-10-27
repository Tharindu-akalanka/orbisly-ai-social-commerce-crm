package lk.crm.api.webhook;

@FunctionalInterface
public interface WebhookEventHandler {
    void process(WebhookInboxEvent event) throws Exception;
}
