package lk.crm.api.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class MediaStorageServiceTest {
    @TempDir Path tempDir;

    @Test
    void storesPrivateMediaUnderTenantKeyAndCalculatesDigest() throws Exception {
        MediaStorageService service = new MediaStorageService(tempDir.toString());
        UUID tenantId = UUID.randomUUID();
        var file = new MockMultipartFile("file", "../product.png", "image/png", "test-image".getBytes());

        var stored = service.store(tenantId, file);

        assertThat(stored.objectKey()).startsWith(tenantId + "/");
        assertThat(stored.originalFilename()).isEqualTo("product.png");
        assertThat(stored.sha256()).hasSize(64);
        assertThat(Files.exists(tempDir.resolve(stored.objectKey()))).isTrue();
        assertThat(new String(service.open(stored.objectKey()).readAllBytes())).isEqualTo("test-image");
    }

    @Test
    void rejectsUnsupportedTypes() {
        MediaStorageService service = new MediaStorageService(tempDir.toString());
        var file = new MockMultipartFile("file", "script.js", "application/javascript", "alert(1)".getBytes());

        assertThatThrownBy(() -> service.store(UUID.randomUUID(), file))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unsupported media type");
    }
}
