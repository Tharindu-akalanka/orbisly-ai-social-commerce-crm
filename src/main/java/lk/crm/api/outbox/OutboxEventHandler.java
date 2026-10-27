package lk.crm.api.outbox;

@FunctionalInterface
public interface OutboxEventHandler {
    void publish(OutboxEvent event) throws Exception;
}
