package lk.crm.api.knowledge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.inventory.InventoryBalanceRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class BusinessKnowledgeFactControllerTest {
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final BusinessKnowledgeFactRepository facts = mock(BusinessKnowledgeFactRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final BusinessKnowledgeFactService knowledge = new BusinessKnowledgeFactService(
            facts, products, mock(ProductVariantRepository.class), mock(InventoryBalanceRepository.class));
    private final BusinessKnowledgeFactController controller =
            new BusinessKnowledgeFactController(tenantAccess, facts, knowledge);
    private final UUID tenantId = UUID.randomUUID();

    @BeforeEach
    void setTenant() {
        when(tenantAccess.currentTenantId()).thenReturn(tenantId);
    }

    @Test
    void rejectsProductFromAnotherTenant() {
        UUID productId = UUID.randomUUID();
        when(products.existsByIdAndTenantId(productId, tenantId)).thenReturn(false);

        ResponseStatusException error =
                assertThrows(ResponseStatusException.class, () -> controller.relevant(productId, "en", null, 25));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void returnsCappedTenantScopedRelevantFacts() {
        UUID productId = UUID.randomUUID();
        when(products.existsByIdAndTenantId(productId, tenantId)).thenReturn(true);
        when(facts.findRelevant(eq(tenantId), eq(productId), eq("si"), eq("size"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(java.util.List.of()));

        controller.relevant(productId, "si", " size ", 10);

        org.mockito.Mockito.verify(facts).findRelevant(tenantId, productId, "si", "size", PageRequest.of(0, 10));
    }

    @Test
    void rejectsUnboundedResultLimit() {
        ResponseStatusException error =
                assertThrows(ResponseStatusException.class, () -> controller.relevant(null, "en", null, 101));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
