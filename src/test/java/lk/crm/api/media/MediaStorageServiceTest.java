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
    @TempDir
    Path tempDir;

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

    @Test
    void productPhotosAreDecodedAndNormalizedInsteadOfServingUploadedBytes() throws Exception {
        var original = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(
                new java.awt.image.BufferedImage(3, 2, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", original);
        original.write("untrusted-trailing-content".getBytes());
        var service = new MediaStorageService(tempDir.toString());
        var stored = service.storeProductPhoto(
                UUID.randomUUID(), new MockMultipartFile("file", "photo.png", "image/png", original.toByteArray()));
        byte[] bytes = service.open(stored.objectKey()).readAllBytes();
        assertThat(new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1))
                .doesNotContain("untrusted-trailing-content");
        assertThat(javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes))
                        .getWidth())
                .isEqualTo(3);
        assertThat(stored.contentType()).isEqualTo("image/png");
    }

    @Test
    void productPhotosRejectSpoofedRasterContent() {
        var service = new MediaStorageService(tempDir.toString());
        assertThatThrownBy(() -> service.storeProductPhoto(
                        UUID.randomUUID(),
                        new MockMultipartFile("file", "photo.png", "image/png", "<svg onload='alert(1)'/>".getBytes())))
                .isInstanceOf(ResponseStatusException.class);
    }
}
