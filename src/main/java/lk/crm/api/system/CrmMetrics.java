package lk.crm.api.system;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CrmMetrics {
    private final MeterRegistry registry;
    public CrmMetrics(MeterRegistry registry) { this.registry = registry; }
    public void httpError(int status) { registry.counter("crm.http.errors", "status", Integer.toString(status)).increment(); }
    public void outboxClaimed(int count) { registry.counter("crm.outbox.claimed").increment(count); }
    public void outboxPublished() { registry.counter("crm.outbox.published").increment(); }
    public void outboxFailed(String outcome) { registry.counter("crm.outbox.failures", "outcome", outcome).increment(); }
    public void aiBlocked(String reason) { registry.counter("crm.ai.blocked", "reason", reason).increment(); }
    public void billingEvent(String status, boolean duplicate) { registry.counter("crm.billing.events", "status", status, "duplicate", Boolean.toString(duplicate)).increment(); }
}
