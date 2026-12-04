package com.colima.pim.repository;

import com.colima.pim.TestServiceTokens;
import com.colima.pim.TestcontainersConfiguration;
import com.colima.pim.model.MediaAsset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
@Transactional
class MediaRepositoryTest {

    @Autowired
    MediaRepository media;

    @Autowired
    JdbcClient jdbc;

    @Test
    void savesAnImageAndAssignsItToTheProduct() {
        long productId = media.findProductIdWithoutImage("CEM-001").orElseThrow();
        MediaAsset asset = asset("pim/products/1/a.webp");

        media.insert(asset);
        media.assignProductImage(productId, asset.id());

        assertThat(media.findProductIdWithoutImage("CEM-001")).isEmpty();
        assertThat(jdbc.sql("SELECT object_key FROM media_asset WHERE id = ?").param(asset.id())
                .query(String.class).single()).isEqualTo(asset.objectKey());
    }

    @Test
    void findsNothingForAnUnknownSku() {
        assertThat(media.findProductIdWithoutImage("NOPE")).isEmpty();
    }

    @Test
    void rejectsARepeatedObjectKey() {
        media.insert(asset("pim/products/1/b.webp"));

        assertThatThrownBy(() -> media.insert(asset("pim/products/1/b.webp")))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private static MediaAsset asset(String objectKey) {
        return new MediaAsset(UUID.randomUUID(), "colima-public", objectKey, "image/webp", 3, "0".repeat(64), null);
    }
}
