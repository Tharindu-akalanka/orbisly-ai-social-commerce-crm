package lk.crm.api.billing;

import java.util.List;

/** Stable entitlement response; provider-specific billing details stay out of clients. */
public record SubscriptionEntitlements(
        String planCode,
        String subscriptionStatus,
        boolean crmAccess,
        boolean aiAccess,
        boolean channelConnections,
        boolean orderManagement,
        boolean mediaStorage,
        List<String> limitations) {
    public static SubscriptionEntitlements from(TenantSubscription subscription) {
        boolean active = "ACTIVE".equals(subscription.getStatus());
        return new SubscriptionEntitlements(
                subscription.getPlanCode(), subscription.getStatus(), active, active, active, active, active,
                active ? List.of() : List.of("Subscription is not active; contact the account owner"));
    }
}
