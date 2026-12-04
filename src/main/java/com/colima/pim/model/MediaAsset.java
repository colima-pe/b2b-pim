package com.colima.pim.model;

import java.util.UUID;

public record MediaAsset(
        UUID id,
        String bucket,
        String objectKey,
        String contentType,
        long sizeBytes,
        String checksum,
        String originalName) {
}
