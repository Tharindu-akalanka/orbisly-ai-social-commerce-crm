package lk.crm.api.knowledge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class BusinessKnowledgeFactTest {
    @Test
    void supportsGlobalAndProductSpecificFactsAndArchive() {
        UUID tenantId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        BusinessKnowledgeFact global =
                new BusinessKnowledgeFact(tenantId, null, "DELIVERY", "delivery_fee", "LKR 350", "en");
        BusinessKnowledgeFact product =
                new BusinessKnowledgeFact(tenantId, productId, "SIZE_CHART", "waist_32", "32 inch", "en");

        assertNull(global.getProductId());
        assertEquals(productId, product.getProductId());
        assertEquals("ACTIVE", product.getStatus());

        product.archive();

        assertEquals("ARCHIVED", product.getStatus());
        assertTrue(product.getUpdatedAt().compareTo(product.getCreatedAt()) >= 0);
    }
}
