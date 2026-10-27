package lk.crm.api.system;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void reportsThatLivePaymentsAreDisabled() {
        Map<String, Object> response = new HealthController().health();

        assertThat(response).containsEntry("status", "ok");
        assertThat(response).containsEntry("paymentGateway", "disabled");
    }
}
