package lk.crm.api.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChannelConnectionTest {
    @Test
    void credentialRotationKeepsLiveActivationDisabled() {
        ChannelConnection connection = new ChannelConnection(UUID.randomUUID(), "WHATSAPP", "account-1", "secret-ref-1");
        connection.update("secret-ref-2", "CONNECTED");
        assertThat(connection.getCredentialReference()).isEqualTo("secret-ref-2");
        assertThat(connection.getStatus()).isEqualTo("CONNECTED");
        assertThat(connection.isLiveEnabled()).isFalse();
        assertThatThrownBy(() -> connection.update(null, "INVALID")).isInstanceOf(IllegalArgumentException.class);
    }
}
