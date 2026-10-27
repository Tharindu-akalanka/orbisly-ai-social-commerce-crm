package lk.crm.api.billing;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class TenantSubscriptionTest {
    @Test void starterPlanHasConfiguredMonthlyBase() {
        TenantSubscription subscription = new TenantSubscription(UUID.randomUUID());
        assertThat(subscription.getPlanCode()).isEqualTo("STARTER");
        assertThat(subscription.getBaseAmountMinor()).isEqualTo(200000);
        assertThat(subscription.getStatus()).isEqualTo("ACTIVE");
    }
}
