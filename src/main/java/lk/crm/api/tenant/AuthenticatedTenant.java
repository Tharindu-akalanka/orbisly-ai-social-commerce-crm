package lk.crm.api.tenant;

import java.util.UUID;

public record AuthenticatedTenant(UUID tenantId, UUID userId) {}
