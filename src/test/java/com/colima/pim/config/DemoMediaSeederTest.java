package com.colima.pim.config;

import com.colima.pim.repository.MediaRepository;
import com.colima.pim.service.MediaService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

class DemoMediaSeederTest {

    private final MediaRepository media = mock(MediaRepository.class);
    private final MediaService service = mock(MediaService.class);
    private final DemoMediaSeeder seeder = new DemoMediaSeeder(media, service);

    // Products that already have an image are skipped
    @Test
    void loadsOnlyProductsWithoutImage() throws IOException {
        given(media.findProductIdWithoutImage("CEM-001")).willReturn(Optional.of(1L));

        seeder.run(null);

        then(service).should().setProductImage(eq(1L), eq("CEM-001.webp"), eq("image/webp"), any());
        then(service).should(times(1)).setProductImage(anyLong(), any(), any(), any());
    }

    // One failed image does not stop the others
    @Test
    void continuesWhenOneImageFails() throws IOException {
        given(media.findProductIdWithoutImage("CEM-001")).willReturn(Optional.of(1L));
        given(media.findProductIdWithoutImage("CEM-002")).willReturn(Optional.of(2L));
        given(service.setProductImage(eq(1L), any(), any(), any())).willThrow(new IllegalStateException("down"));

        seeder.run(null);

        then(service).should().setProductImage(eq(2L), eq("CEM-002.webp"), eq("image/webp"), any());
    }
}
