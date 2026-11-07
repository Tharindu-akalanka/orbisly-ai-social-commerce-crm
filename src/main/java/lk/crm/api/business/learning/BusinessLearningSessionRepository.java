package lk.crm.api.business.learning;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BusinessLearningSessionRepository extends JpaRepository<BusinessLearningSession, UUID> {
    @Modifying
    @Query(value = """
        INSERT INTO business_learning_sessions (tenant_id, language, transcript, pending_facts, version, updated_at)
        VALUES (:tenantId, :language, '[]'::jsonb, '[]'::jsonb, 0, CURRENT_TIMESTAMP)
        ON CONFLICT (tenant_id) DO NOTHING
        """, nativeQuery = true)
    void ensureSession(@Param("tenantId") UUID tenantId, @Param("language") String language);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select session from BusinessLearningSession session where session.tenantId = :tenantId")
    Optional<BusinessLearningSession> findForUpdate(@Param("tenantId") UUID tenantId);
}
