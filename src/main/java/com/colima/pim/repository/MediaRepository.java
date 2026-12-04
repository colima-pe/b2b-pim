package com.colima.pim.repository;

import com.colima.pim.model.MediaAsset;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class MediaRepository {

    private final JdbcClient jdbc;

    public MediaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> findProductIdWithoutImage(String sku) {
        return jdbc.sql("SELECT id FROM product WHERE sku = ? AND image_id IS NULL")
                .param(sku)
                .query(Long.class)
                .optional();
    }

    public void insert(MediaAsset asset) {
        jdbc.sql("""
                        INSERT INTO media_asset (id, bucket, object_key, content_type, size_bytes, checksum, original_name)
                        VALUES (:id, :bucket, :objectKey, :contentType, :sizeBytes, :checksum, :originalName)
                        """)
                .paramSource(asset)
                .update();
    }

    public void assignProductImage(long productId, UUID assetId) {
        jdbc.sql("UPDATE product SET image_id = ? WHERE id = ?")
                .params(assetId, productId)
                .update();
    }
}
