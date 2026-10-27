package lk.crm.api.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DataRightsRequestTest {
    @Test
    void legalHoldPreventsCompletion() {
        DataRightsRequest request = new DataRightsRequest(UUID.randomUUID(), "EXPORT", "key-1", "customer request", UUID.randomUUID());
        request.setLegalHold(true);
        assertThatThrownBy(() -> request.updateStatus("COMPLETED")).isInstanceOf(IllegalStateException.class);
        request.updateStatus("ON_HOLD");
        assertThat(request.getStatus()).isEqualTo("ON_HOLD");
    }

    @Test
    void deletionCannotBeMarkedCompleteByTheRequestApi() {
        DataRightsRequest request = new DataRightsRequest(UUID.randomUUID(), "DELETION", "key-2", null, null);
        assertThatThrownBy(() -> request.updateStatus("COMPLETED")).isInstanceOf(IllegalStateException.class);
        assertThat(request.getStatus()).isEqualTo("REQUESTED");
    }
}
