package com.colima.pim.config;

import com.colima.pim.repository.MediaRepository;
import com.colima.pim.service.MediaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Uploads the demo images of products that have none; each file is named after its SKU
@Component
@ConditionalOnBooleanProperty("pim.storage.seed-demo")
class DemoMediaSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoMediaSeeder.class);

    private final MediaRepository media;
    private final MediaService service;

    DemoMediaSeeder(MediaRepository media, MediaService service) {
        this.media = media;
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        for (Resource file : new PathMatchingResourcePatternResolver().getResources("classpath*:demo-media/*.webp")) {
            String name = file.getFilename();
            try {
                byte[] content = file.getContentAsByteArray();
                media.findProductIdWithoutImage(name.replace(".webp", ""))
                        .ifPresent(id -> service.setProductImage(id, name, "image/webp", content));
            } catch (RuntimeException e) {
                // The catalog must start even if the storage fails
                log.warn("Demo image not loaded: {}", name, e);
            }
        }
    }
}
