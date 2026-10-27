package lk.crm.api.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class InventoryBalanceTest {
    @Test
    void rejectsAdjustmentsThatWouldMakeStockNegative() {
        InventoryBalance balance = new InventoryBalance(UUID.randomUUID(), UUID.randomUUID(), null, "base");
        balance.adjust(5);

        assertThat(balance.getOnHand()).isEqualTo(5);
        assertThatThrownBy(() -> balance.adjust(-6))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(balance.getOnHand()).isEqualTo(5);
    }
}
