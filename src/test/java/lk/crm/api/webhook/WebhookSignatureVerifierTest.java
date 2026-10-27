package lk.crm.api.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

class WebhookSignatureVerifierTest {
    @Test
    void acceptsValidMetaStyleSha256SignatureAndRejectsTampering() throws Exception {
        String body = "{\"event\":\"message\"}";
        String secret = "test-secret";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier();

        assertThat(verifier.verifySha256(body, signature, secret)).isTrue();
        assertThat(verifier.verifySha256(body + "!", signature, secret)).isFalse();
        assertThat(verifier.verifySha256(body, "sha1=" + signature.substring(7), secret)).isFalse();
    }
}
