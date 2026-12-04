package com.colima.pim.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("pim.storage")
public record StorageProperties(
        URI endpoint,
        String accessKey,
        String secretKey,
        String publicBucket,
        String publicBaseUrl) {
}
