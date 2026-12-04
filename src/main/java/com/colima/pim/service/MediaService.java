package com.colima.pim.service;

import com.colima.pim.client.StorageClient;
import com.colima.pim.config.StorageProperties;
import com.colima.pim.model.MediaAsset;
import com.colima.pim.repository.MediaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaService {

    static final int MAX_IMAGE_BYTES = 2 * 1024 * 1024;

    private static final Map<String, String> IMAGE_EXTENSIONS =
            Map.of("image/webp", "webp", "image/jpeg", "jpg", "image/png", "png");

    private final MediaRepository media;
    private final StorageClient storage;
    private final String bucket;

    public MediaService(MediaRepository media, StorageClient storage, StorageProperties properties) {
        this.media = media;
        this.storage = storage;
        this.bucket = properties.publicBucket();
    }

    // Uploads first, so the database never points to a missing file
    @Transactional
    public MediaAsset setProductImage(long productId, String originalName, String contentType, byte[] content) {
        String extension = IMAGE_EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported image type: " + contentType);
        }
        if (content.length == 0 || content.length > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Invalid image size: " + content.length);
        }
        UUID id = UUID.randomUUID();
        String objectKey = "pim/products/%d/%s.%s".formatted(productId, id, extension);
        MediaAsset asset = new MediaAsset(
                id, bucket, objectKey, contentType, content.length, sha256(content), originalName);
        storage.upload(bucket, objectKey, content, contentType);
        media.insert(asset);
        media.assignProductImage(productId, id);
        return asset;
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
