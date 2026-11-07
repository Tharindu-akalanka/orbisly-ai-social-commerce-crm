package lk.crm.api.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditEventService {
    private final AuditEventRepository repository;
    private final ObjectMapper objectMapper;

    public AuditEventService(AuditEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public AuditEvent record(UUID tenantId, String action, String entityType, UUID entityId, String metadata) {
        return repository.save(new AuditEvent(tenantId, currentActorId(), action, entityType, entityId, metadata));
    }

    public AuditEvent record(UUID tenantId, String action, String entityType, UUID entityId, Map<String, ?> metadata) {
        try {
            return record(tenantId, action, entityType, entityId, objectMapper.writeValueAsString(metadata));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Audit metadata could not be encoded", exception);
        }
    }

    private static UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UUID id ? id : null;
    }
}
