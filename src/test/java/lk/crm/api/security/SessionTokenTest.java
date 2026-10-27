package lk.crm.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SessionTokenTest {
    @Test
    void revokeMarksTokenInvalid() {
        SessionToken token = new SessionToken(UUID.randomUUID(), "hash", Instant.now().plusSeconds(3600));

        assertThat(token.getRevokedAt()).isNull();
        token.revoke();
        assertThat(token.getRevokedAt()).isNotNull();
    }
}
