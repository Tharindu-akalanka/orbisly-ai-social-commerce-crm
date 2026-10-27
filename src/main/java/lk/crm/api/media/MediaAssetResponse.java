package lk.crm.api.media;

import java.time.Instant;
import java.util.UUID;

public record MediaAssetResponse(UUID id, UUID productId, String originalFilename, String contentType,
                                 long sizeBytes, String sha256, String status, Instant createdAt) {
    static MediaAssetResponse from(MediaAsset asset) {
        return new MediaAssetResponse(asset.getId(), asset.getProductId(), asset.getOriginalFilename(),
                asset.getContentType(), asset.getSizeBytes(), asset.getSha256(), asset.getStatus(), asset.getCreatedAt());
    }
}
