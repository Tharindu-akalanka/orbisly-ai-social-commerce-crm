package lk.crm.api.knowledge;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BusinessKnowledgeFactRepository extends JpaRepository<BusinessKnowledgeFact, UUID> {
    long countByTenantIdAndStatusAndProductIdIsNull(UUID tenantId, String status);

    List<BusinessKnowledgeFact> findAllByTenantIdOrderByUpdatedAtDesc(UUID tenantId);

    Optional<BusinessKnowledgeFact> findByIdAndTenantId(UUID id, UUID tenantId);

    List<BusinessKnowledgeFact> findAllByTenantIdAndStatusOrderByUpdatedAtDesc(UUID tenantId, String status);

    @Query("""
            select fact from BusinessKnowledgeFact fact
            where fact.tenantId = :tenantId and fact.status = 'ACTIVE'
              and (fact.productId is null or fact.productId = :productId)
              and (fact.language = :language or fact.language = 'en')
              and (cast(:query as string) is null or
                   lower(fact.category) like lower(concat('%', cast(:query as string), '%')) or
                   lower(fact.factKey) like lower(concat('%', cast(:query as string), '%')) or
                   lower(fact.factValue) like lower(concat('%', cast(:query as string), '%')))
            order by case when fact.productId = :productId then 0 else 1 end, fact.updatedAt desc
            """)
    Page<BusinessKnowledgeFact> findRelevant(
            @Param("tenantId") UUID tenantId,
            @Param("productId") UUID productId,
            @Param("language") String language,
            @Param("query") String query,
            Pageable pageable);
}
