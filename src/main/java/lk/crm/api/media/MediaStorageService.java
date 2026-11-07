package lk.crm.api.media;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MediaStorageService {
    static final long MAX_BYTES = 25L * 1024L * 1024L;
    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "video/mp4", "application/pdf");

    private final Path root;

    public MediaStorageService(@Value("${crm.media.root:var/media}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public StoredMedia store(UUID tenantId, MultipartFile file) {
        validate(file);
        String contentType = file.getContentType().toLowerCase(Locale.ROOT);
        String originalFilename = safeFilename(file.getOriginalFilename());
        String objectKey = tenantId + "/" + UUID.randomUUID();
        Path destination = safeResolve(objectKey);
        try {
            Files.createDirectories(destination.getParent());
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            String digest = sha256(destination);
            return new StoredMedia(objectKey, originalFilename, contentType, file.getSize(), digest);
        } catch (IOException e) {
            deleteQuietly(destination);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Media could not be stored");
        }
    }

    public InputStream open(String objectKey) {
        try {
            Path path = safeResolve(objectKey);
            if (!Files.isRegularFile(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found");
            return Files.newInputStream(path);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media not found");
        }
    }

    /** Decode and re-encode bounded raster photos; original uploaded bytes are never served. */
    public StoredMedia storeProductPhoto(UUID tenantId, MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > 10L * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a JPEG or PNG photo up to 10 MB");
        Path destination = safeResolve(tenantId + "/" + UUID.randomUUID());
        try (var input = javax.imageio.ImageIO.createImageInputStream(file.getInputStream())) {
            var readers = javax.imageio.ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Invalid photo");
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!Set.of("jpeg", "jpg", "png").contains(format)) throw new IOException("Unsupported photo");
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > 20000000L)
                    throw new IOException("Photo dimensions exceed limit");
                var image = reader.read(0);
                Files.createDirectories(destination.getParent());
                if (!javax.imageio.ImageIO.write(image, "png", destination.toFile()))
                    throw new IOException("Photo encoding failed");
                String objectKey = root.relativize(destination).toString().replace('\\', '/');
                return new StoredMedia(
                        objectKey, "product-photo.png", "image/png", Files.size(destination), sha256(destination));
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException exception) {
            deleteQuietly(destination);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Choose a valid JPEG or PNG photo, up to 10 MB and 20 megapixels");
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Media is empty or exceeds the 25 MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported media type");
        }
    }

    private Path safeResolve(String objectKey) {
        Path resolved = root.resolve(objectKey).normalize();
        if (!resolved.startsWith(root)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid media key");
        return resolved;
    }

    private static String safeFilename(String filename) {
        String value = filename == null || filename.isBlank()
                ? "upload"
                : Path.of(filename).getFileName().toString();
        return value.length() > 255 ? value.substring(0, 255) : value;
    }

    private static String sha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = Files.newInputStream(path)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    public record StoredMedia(
            String objectKey, String originalFilename, String contentType, long sizeBytes, String sha256) {}
}
