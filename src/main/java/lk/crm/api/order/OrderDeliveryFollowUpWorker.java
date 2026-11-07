package lk.crm.api.order;

import java.time.Instant;
import lk.crm.api.tenant.TenantRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "crm.fulfillment.follow-up-enabled", havingValue = "true")
public class OrderDeliveryFollowUpWorker {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(OrderDeliveryFollowUpWorker.class);
    private final TenantRepository tenants;
    private final OrderFulfillmentService fulfillment;

    public OrderDeliveryFollowUpWorker(TenantRepository tenants, OrderFulfillmentService fulfillment) {
        this.tenants = tenants;
        this.fulfillment = fulfillment;
    }

    @Scheduled(fixedDelayString = "${crm.fulfillment.follow-up-poll-ms:60000}")
    public void poll() {
        for (var tenant : tenants.findAllByStatusOrderByCreatedAtAsc("ACTIVE")) {
            try {
                fulfillment.queueDueFollowUps(tenant.getId(), Instant.now());
            } catch (RuntimeException exception) {
                // Continue other tenants without logging customer data or provider responses.
                LOG.warn("Delivery follow-up polling failed for tenant {}", tenant.getId());
            }
        }
    }
}
