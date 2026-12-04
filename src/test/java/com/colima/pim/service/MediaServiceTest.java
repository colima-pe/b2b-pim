package com.colima.pim.service;

import com.colima.pim.client.StorageClient;
import com.colima.pim.config.StorageProperties;
import com.colima.pim.model.MediaAsset;
import com.colima.pim.repository.MediaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

class MediaServiceTest {

    private final MediaRepository media = mock(MediaRepository.class);
    private final StorageClient storage = mock(StorageClient.class);
    private final MediaService service = new MediaService(media, storage,
            new StorageProperties(URI.create("http://storage"), "key", "secret", "colima-public", "/media"));

    // Uploads the file before registering its data
    @Test
    void uploadsAndThenRegistersTheImage() {
        byte[] content = "abc".getBytes();

        MediaAsset asset = service.setProductImage(7, "a.webp", "image/webp", content);

        assertThat(asset.objectKey()).isEqualTo("pim/products/7/" + asset.id() + ".webp");
        assertThat(asset.sizeBytes()).isEqualTo(3);
        assertThat(asset.checksum())
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");

        InOrder order = inOrder(storage, media);
        then(storage).should(order).upload("colima-public", asset.objectKey(), content, "image/webp");
        then(media).should(order).insert(asset);
        then(media).should(order).assignProductImage(7, asset.id());
    }

    // Only WebP, JPG and PNG are accepted
    @ParameterizedTest
    @ValueSource(strings = {"image/gif", "application/pdf"})
    void rejectsUnsupportedTypes(String contentType) {
        byte[] content = new byte[1];

        assertThatThrownBy(() -> service.setProductImage(1, "a", contentType, content))
                .isInstanceOf(IllegalArgumentException.class);

        then(storage).shouldHaveNoInteractions();
        then(media).shouldHaveNoInteractions();
    }

    // Empty or oversized files are rejected
    @ParameterizedTest
    @ValueSource(ints = {0, MediaService.MAX_IMAGE_BYTES + 1})
    void rejectsInvalidSizes(int size) {
        byte[] content = new byte[size];

        assertThatThrownBy(() -> service.setProductImage(1, "a.png", "image/png", content))
                .isInstanceOf(IllegalArgumentException.class);

        then(storage).shouldHaveNoInteractions();
        then(media).shouldHaveNoInteractions();
    }

    // A failed upload leaves the database untouched
    @Test
    void savesNothingWhenTheUploadFails() {
        willThrow(new IllegalStateException("down")).given(storage).upload(any(), any(), any(), any());

        assertThatThrownBy(() -> service.setProductImage(1, "a.jpg", "image/jpeg", new byte[1]))
                .isInstanceOf(IllegalStateException.class);

        then(media).shouldHaveNoInteractions();
    }
}
