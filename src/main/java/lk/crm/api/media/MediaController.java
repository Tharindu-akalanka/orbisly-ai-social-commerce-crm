package lk.crm.api.media;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;

import lk.crm.api.catalog.ProductRepository;
import lk.crm.api.tenant.TenantAccessService;

@RestController
@RequestMapping("/api/v1/catalog/products/{productId}/media")
public class MediaController {
    private final TenantAccessService tenantAccessService;
    private final ProductRepository productRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageService mediaStorageService;

    public MediaController(TenantAccessService tenantAccessService, ProductRepository productRepository,
                           MediaAssetRepository mediaAssetRepository, MediaStorageService mediaStorageService) {
        this.tenantAccessService = tenantAccessService; this.productRepository = productRepository;
        this.mediaAssetRepository = mediaAssetRepository; this.mediaStorageService = mediaStorageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TENANT_OWNER','ADMIN','CATALOG_MANAGER')")
    public MediaAssetResponse upload(@PathVariable UUID productId, @RequestPart("file") MultipartFile file) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        MediaStorageService.StoredMedia stored = mediaStorageService.store(tenantId, file);
        MediaAsset asset = mediaAssetRepository.save(new MediaAsset(tenantId, productId, stored.objectKey(),
                stored.originalFilename(), stored.contentType(), stored.sizeBytes(), stored.sha256()));
        return MediaAssetResponse.from(asset);
    }

    @GetMapping
    public List<MediaAssetResponse> list(@PathVariable UUID productId) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        return mediaAssetRepository.findAllByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId)
                .stream().map(MediaAssetResponse::from).toList();
    }

    @GetMapping("/{mediaId}/content")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID productId, @PathVariable UUID mediaId) {
        UUID tenantId = tenantAccessService.currentTenantId();
        requireProduct(tenantId, productId);
        MediaAsset asset = mediaAssetRepository.findByIdAndTenantId(mediaId, tenantId)
                .filter(item -> item.getProductId().equals(productId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found"));
        InputStream stream = mediaStorageService.open(asset.getObjectKey());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(asset.getContentType()));
        headers.setContentDisposition(ContentDisposition.inline().filename(asset.getOriginalFilename()).build());
        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(stream));
    }

    private void requireProduct(UUID tenantId, UUID productId) {
        productRepository.findById(productId).filter(product -> product.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
