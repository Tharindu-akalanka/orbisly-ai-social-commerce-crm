package lk.crm.api.business;

import java.util.List;
import lk.crm.api.business.learning.LearningAssistant;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.channel.ChannelConnectionRepository;
import lk.crm.api.knowledge.BusinessKnowledgeFactRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Owner-facing setup progress; saved channel metadata is never proof of a working connection. */
@RestController
@RequestMapping("/api/v1/business-setup")
@PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN')")
public class BusinessSetupController {
    private final TenantAccessService tenantAccess;
    private final BusinessProfileRepository profiles;
    private final ProductRepository products;
    private final BusinessKnowledgeFactRepository facts;
    private final ChannelConnectionRepository channels;
    private final LearningAssistant assistant;

    public BusinessSetupController(
            TenantAccessService tenantAccess,
            BusinessProfileRepository profiles,
            ProductRepository products,
            BusinessKnowledgeFactRepository facts,
            ChannelConnectionRepository channels,
            LearningAssistant assistant) {
        this.tenantAccess = tenantAccess;
        this.profiles = profiles;
        this.products = products;
        this.facts = facts;
        this.channels = channels;
        this.assistant = assistant;
    }

    @GetMapping
    public SetupProgress get() {
        var tenantId = tenantAccess.currentTenantId();
        var profile = profiles.findByTenantId(tenantId).orElse(null);
        long productCount = products.countByTenantIdAndStatus(tenantId, "ACTIVE");
        long factCount = facts.countByTenantIdAndStatusAndProductIdIsNull(tenantId, "ACTIVE");
        var savedChannels = channels.findAllByTenantIdOrderByCreatedAtDesc(tenantId);
        var channelProgress = List.of("WHATSAPP", "MESSENGER").stream()
                .map(provider -> new ChannelProgress(
                        provider,
                        savedChannels.stream().anyMatch(channel -> provider.equals(channel.getProvider()))
                                ? "SAVED_NOT_LIVE"
                                : "PLATFORM_SETUP_REQUIRED",
                        false))
                .toList();
        boolean profileReady = profile != null
                && profile.getDescription() != null
                && !profile.getDescription().isBlank();
        int completed = (profileReady ? 1 : 0) + (productCount > 0 ? 1 : 0) + (factCount > 0 ? 1 : 0);
        return new SetupProgress(
                profile, productCount, factCount, completed, 4, assistant.mode(), false, channelProgress);
    }

    public record ChannelProgress(String provider, String status, boolean liveEnabled) {}

    public record SetupProgress(
            BusinessProfile profile,
            long activeProductCount,
            long businessFactCount,
            int completedSteps,
            int totalSteps,
            String aiMode,
            boolean automaticRepliesAvailable,
            List<ChannelProgress> channels) {}
}
