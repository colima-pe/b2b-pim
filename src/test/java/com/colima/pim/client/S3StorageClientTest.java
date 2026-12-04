package com.colima.pim.client;

import com.colima.pim.TestServiceTokens;
import com.colima.pim.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("component")
@Testcontainers
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
class S3StorageClientTest {

    private static final String CREDENTIALS = """
            {"identities": [{"name": "test",
              "credentials": [{"accessKey": "test", "secretKey": "test-secret"}],
              "actions": ["Admin"]}]}
            """;

    @Container
    static final GenericContainer<?> STORAGE = new GenericContainer<>("chrislusf/seaweedfs:4.56")
            .withCopyToContainer(Transferable.of(CREDENTIALS, 0644), "/tmp/s3.json")
            .withCommand("server", "-ip=127.0.0.1", "-ip.bind=0.0.0.0", "-s3", "-s3.port=8333",
                    "-s3.config=/tmp/s3.json")
            .withExposedPorts(8333)
            .waitingFor(Wait.forHttp("/healthz").forPort(8333));

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("pim.storage.endpoint",
                () -> "http://" + STORAGE.getHost() + ":" + STORAGE.getMappedPort(8333));
        registry.add("pim.storage.access-key", () -> "test");
        registry.add("pim.storage.secret-key", () -> "test-secret");
    }

    // The server may need a moment before it accepts the bucket
    @BeforeAll
    static void createBucket() throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 30; attempt++) {
            String buckets = STORAGE.execInContainer("sh", "-c",
                    "echo 's3.bucket.create -name colima-public' | weed shell -master=127.0.0.1:9333 >/dev/null 2>&1;"
                            + " echo s3.bucket.list | weed shell -master=127.0.0.1:9333").getStdout();
            if (buckets.contains("colima-public")) {
                return;
            }
            Thread.sleep(1000);
        }
        throw new IllegalStateException("Bucket not created");
    }

    @Autowired
    StorageClient client;

    @Autowired
    S3Client s3;

    @Test
    void uploadsAFileWithItsContentType() {
        byte[] content = "image".getBytes();

        client.upload("colima-public", "pim/products/1/a.webp", content, "image/webp");

        ResponseBytes<GetObjectResponse> stored = s3.getObjectAsBytes(
                request -> request.bucket("colima-public").key("pim/products/1/a.webp"));
        assertThat(stored.asByteArray()).isEqualTo(content);
        assertThat(stored.response().contentType()).isEqualTo("image/webp");
    }
}
