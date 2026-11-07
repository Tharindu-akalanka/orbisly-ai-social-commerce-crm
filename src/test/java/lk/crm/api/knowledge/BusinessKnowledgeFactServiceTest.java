package lk.crm.api.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.crm.api.catalog.Product;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.catalog.variant.ProductVariant;
import lk.crm.api.catalog.variant.ProductVariantRepository;
import lk.crm.api.inventory.InventoryBalance;
import lk.crm.api.inventory.InventoryBalanceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;

class BusinessKnowledgeFactServiceTest {
    @Test
    void buildsTenantScopedProductContextWithLivePricesAndAvailableStock() {
        BusinessKnowledgeFactRepository facts = mock(BusinessKnowledgeFactRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        ProductVariantRepository variants = mock(ProductVariantRepository.class);
        InventoryBalanceRepository balances = mock(InventoryBalanceRepository.class);
        BusinessKnowledgeFactService service = new BusinessKnowledgeFactService(facts, products, variants, balances);
        UUID tenantId = UUID.randomUUID();
        Product product = new Product(
                tenantId,
                "Denim shirt",
                "Cotton denim",
                125000,
                "LKR",
                "DENIM-1",
                "IN_STOCK",
                "https://store.example.test/denim-1",
                "{\"fabric\":\"cotton\"}");
        ProductVariant variant = new ProductVariant(
                tenantId, product.getId(), "Size M", "DENIM-1-M", null, "IN_STOCK", "{\"size\":\"M\"}");
        InventoryBalance stock = new InventoryBalance(
                tenantId, product.getId(), variant.getId(), product.getId() + ":" + variant.getId());
        stock.adjust(12);
        stock.reserve(3);
        when(products.existsByIdAndTenantId(product.getId(), tenantId)).thenReturn(true);
        when(products.findByIdAndTenantId(product.getId(), tenantId)).thenReturn(Optional.of(product));
        when(variants.findAllByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, product.getId()))
                .thenReturn(List.of(variant));
        when(balances.findAllByTenantIdAndProductIdOrderByUpdatedAtDesc(tenantId, product.getId()))
                .thenReturn(List.of(stock));
        when(facts.findRelevant(
                        org.mockito.ArgumentMatchers.eq(tenantId),
                        org.mockito.ArgumentMatchers.eq(product.getId()),
                        org.mockito.ArgumentMatchers.eq("si"),
                        org.mockito.ArgumentMatchers.isNull(),
                        org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageImpl<>(List.of()));

        BusinessProductKnowledgeContext context = service.productContext(tenantId, product.getId(), "si");

        assertThat(context.priceMinor()).isEqualTo(125000);
        assertThat(context.currency()).isEqualTo("LKR");
        assertThat(context.variants()).singleElement().satisfies(item -> {
            assertThat(item.priceMinor()).isEqualTo(125000);
            assertThat(item.availableQuantity()).isEqualTo(9);
        });
    }
}
