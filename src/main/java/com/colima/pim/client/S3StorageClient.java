package com.colima.pim.client;

import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

@Component
class S3StorageClient implements StorageClient {

    private final S3Client s3;

    S3StorageClient(S3Client s3) {
        this.s3 = s3;
    }

    @Override
    public void upload(String bucket, String objectKey, byte[] content, String contentType) {
        s3.putObject(request -> request.bucket(bucket).key(objectKey).contentType(contentType),
                RequestBody.fromBytes(content));
    }
}
