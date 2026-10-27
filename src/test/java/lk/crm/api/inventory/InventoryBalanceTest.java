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
        assertThat(balance.getAvailable()).isEqualTo(5);
        assertThatThrownBy(() -> balance.adjust(-6))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(balance.getOnHand()).isEqualTo(5);
    }

    @Test
    void reservesReleasesAndConsumesStockSafely() {
        InventoryBalance balance = new InventoryBalance(UUID.randomUUID(), UUID.randomUUID(), null, "base");
        balance.adjust(10);

        balance.reserve(4);
        assertThat(balance.getOnHand()).isEqualTo(10);
        assertThat(balance.getReserved()).isEqualTo(4);
        assertThat(balance.getAvailable()).isEqualTo(6);

        balance.release(1);
        assertThat(balance.getReserved()).isEqualTo(3);

        balance.consumeReserved(2);
        assertThat(balance.getOnHand()).isEqualTo(8);
        assertThat(balance.getReserved()).isEqualTo(1);
        assertThat(balance.getAvailable()).isEqualTo(7);
    }

    @Test
    void preventsOverReservationAndInvalidReleaseOrConsumption() {
        InventoryBalance balance = new InventoryBalance(UUID.randomUUID(), UUID.randomUUID(), null, "base");
        balance.adjust(2);

        assertThatThrownBy(() -> balance.reserve(3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> balance.release(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> balance.consumeReserved(1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(balance.getOnHand()).isEqualTo(2);
        assertThat(balance.getReserved()).isZero();
    }
}
