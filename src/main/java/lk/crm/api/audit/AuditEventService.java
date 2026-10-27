package lk.crm.api.audit;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditEventService {
    private final AuditEventRepository repository;

    public AuditEventService(AuditEventRepository repository) { this.repository = repository; }

    public AuditEvent record(UUID tenantId, String action, String entityType, UUID entityId, String metadata) {
        return repository.save(new AuditEvent(tenantId, currentActorId(), action, entityType, entityId, metadata));
    }

    private static UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UUID id ? id : null;
    }
}
