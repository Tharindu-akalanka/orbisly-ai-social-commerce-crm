package lk.crm.api.media;

import jakarta.validation.Valid;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.crm.api.audit.AuditEventService;
import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.tenant.TenantAccessService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/catalog/products/{productId}/media")
public class MediaController {
    private final TenantAccessService tenantAccessService;
    private final ProductRepository productRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageService mediaStorageService;
    private final AuditEventService auditEvents;

    public MediaController(
            TenantAccessService tenantAccessService,
            ProductRepository productRepository,
            MediaAssetRepository mediaAssetRepository,
            MediaStorageService mediaStorageService,
            AuditEventService auditEvents) {
        this.tenantAccessService = tenantAccessService;
        this.productRepository = productRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.mediaStorageService = mediaStorageService;
        this.auditEvents = auditEvents;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    public MediaAssetResponse upload(@PathVariable UUID productId, @RequestPart("file") MultipartFile file) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        MediaStorageService.StoredMedia stored = mediaStorageService.store(tenantId, file);
        MediaAsset asset = mediaAssetRepository.save(new MediaAsset(
                tenantId,
                productId,
                stored.objectKey(),
                stored.originalFilename(),
                stored.contentType(),
                stored.sizeBytes(),
                stored.sha256()));
        return MediaAssetResponse.from(asset);
    }

    @GetMapping
    public List<MediaAssetResponse> list(@PathVariable UUID productId) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        return mediaAssetRepository.findAllByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId).stream()
                .map(MediaAssetResponse::from)
                .toList();
    }

    @PostMapping(value = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    public MediaAssetResponse uploadPhoto(@PathVariable UUID productId, @RequestPart("file") MultipartFile file) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        var stored = mediaStorageService.storeProductPhoto(tenantId, file);
        var asset = new MediaAsset(
                tenantId,
                productId,
                stored.objectKey(),
                stored.originalFilename(),
                stored.contentType(),
                stored.sizeBytes(),
                stored.sha256());
        // Only the decoded, normalized raster is released; the general media upload stays quarantined.
        asset.updateScanStatus("CLEAN");
        return MediaAssetResponse.from(mediaAssetRepository.save(asset));
    }

    @GetMapping("/{mediaId}/content")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID productId, @PathVariable UUID mediaId) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        MediaAsset asset = mediaAssetRepository
                .findByIdAndTenantId(mediaId, tenantId)
                .filter(item -> item.getProductId().equals(productId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found"));
        if (!"CLEAN".equals(asset.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Media is not cleared for download");
        InputStream stream = mediaStorageService.open(asset.getObjectKey());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(asset.getContentType()));
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(asset.getOriginalFilename())
                .build());
        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(stream));
    }

    @PatchMapping("/{mediaId}/scan-status")
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    public MediaAssetResponse updateScanStatus(
            @PathVariable UUID productId,
            @PathVariable UUID mediaId,
            @Valid @org.springframework.web.bind.annotation.RequestBody MediaScanStatusRequest request) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        MediaAsset asset = mediaAssetRepository
                .findByIdAndTenantId(mediaId, tenantId)
                .filter(item -> item.getProductId().equals(productId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found"));
        String previous = asset.getStatus();
        try {
            asset.updateScanStatus(request.status().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        MediaAsset saved = mediaAssetRepository.save(asset);
        auditEvents.record(
                tenantId,
                "MEDIA_SCAN_STATUS_UPDATED",
                "MEDIA_ASSET",
                mediaId,
                Map.of("oldStatus", previous, "newStatus", saved.getStatus()));
        return MediaAssetResponse.from(saved);
    }

    private void requireProduct(UUID tenantId, UUID productId) {
        productRepository
                .findById(productId)
                .filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
