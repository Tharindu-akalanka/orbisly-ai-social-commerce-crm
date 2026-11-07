package lk.crm.api.outbox;

@FunctionalInterface
public interface ConsumerInboxHandler {
    /** Must perform database work only; enqueue external effects in the transactional outbox. */
    void process(ConsumerInboxRecord event) throws Exception;
}
