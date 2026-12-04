package com.colima.pim.client;

public interface StorageClient {

    void upload(String bucket, String objectKey, byte[] content, String contentType);
}
