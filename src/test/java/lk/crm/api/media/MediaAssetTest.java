package lk.crm.api.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MediaAssetTest {
    @Test
    void pendingMediaMustBeClearedBeforeDownloadAndQuarantineCannotBeReleasedDirectly() {
        MediaAsset asset = new MediaAsset(UUID.randomUUID(), UUID.randomUUID(), "tenant/key", "image.png", "image/png", 4, "hash");
        assertThat(asset.getStatus()).isEqualTo("PENDING_SCAN");
        asset.updateScanStatus("QUARANTINED");
        assertThatThrownBy(() -> asset.updateScanStatus("CLEAN")).isInstanceOf(IllegalStateException.class);
        asset.updateScanStatus("SCAN_FAILED");
        assertThat(asset.getStatus()).isEqualTo("SCAN_FAILED");
    }
}
