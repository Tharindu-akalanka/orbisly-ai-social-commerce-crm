package lk.crm.api.outbox;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import lk.crm.api.tenant.Tenant;
import lk.crm.api.tenant.TenantRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tenant-fair polling worker. It remains off unless an application explicitly enables it. */
@Component
@EnableScheduling
@ConditionalOnProperty(prefix = "crm.outbox", name = "worker-enabled", havingValue = "true")
public class OutboxWorker {
    private final TenantRepository tenants;
    private final OutboxEventDispatcher dispatcher;
    private final OutboxEventHandler handler;
    private final int batchSize;
    private final AtomicInteger nextTenant = new AtomicInteger();

    public OutboxWorker(
            TenantRepository tenants,
            OutboxEventDispatcher dispatcher,
            OutboxEventHandler handler,
            @org.springframework.beans.factory.annotation.Value("${crm.outbox.batch-size:10}") int batchSize) {
        this.tenants = tenants;
        this.dispatcher = dispatcher;
        this.handler = handler;
        this.batchSize = Math.max(1, Math.min(100, batchSize));
    }

    @Scheduled(fixedDelayString = "${crm.outbox.poll-interval-ms:1000}")
    public void poll() {
        List<Tenant> activeTenants = tenants.findAllByStatusOrderByCreatedAtAsc("ACTIVE");
        if (activeTenants.isEmpty()) return;
        int start = Math.floorMod(nextTenant.getAndIncrement(), activeTenants.size());
        for (int offset = 0; offset < activeTenants.size(); offset++) {
            Tenant tenant = activeTenants.get((start + offset) % activeTenants.size());
            dispatcher.dispatchBatch(tenant.getId(), batchSize, handler);
        }
    }
}
