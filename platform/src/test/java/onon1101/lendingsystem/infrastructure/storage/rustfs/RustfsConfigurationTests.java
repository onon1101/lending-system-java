package onon1101.lendingsystem.infrastructure.storage.rustfs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

class RustfsConfigurationTests {
    private final RustfsProperties properties =
            new RustfsProperties(
                    true,
                    "http://localhost:9000",
                    "test-access",
                    "test-secret",
                    "lending-test",
                    "us-east-1",
                    "http://localhost:9000/lending-test");

    @Test
    void reportsAccessibleBucketAsHealthy() {
        S3Client client = mock(S3Client.class);
        when(client.headBucket(any(HeadBucketRequest.class)))
                .thenReturn(HeadBucketResponse.builder().build());
        assertEquals(Status.UP, new RustfsHealthIndicator(client, properties).health().getStatus());
    }

    @Test
    void reportsMissingBucketAndDeniedAccessAsUnhealthy() {
        S3Client client = mock(S3Client.class);
        when(client.headBucket(any(HeadBucketRequest.class)))
                .thenThrow(S3Exception.builder().statusCode(404).build());
        var missing = new RustfsHealthIndicator(client, properties).health();
        assertEquals(Status.DOWN, missing.getStatus());
        assertEquals("Required bucket does not exist", missing.getDetails().get("reason"));

        doThrow(S3Exception.builder().statusCode(403).build())
                .when(client)
                .headBucket(any(HeadBucketRequest.class));
        var denied = new RustfsHealthIndicator(client, properties).health();
        assertEquals(Status.DOWN, denied.getStatus());
        assertEquals("Bucket access failed", denied.getDetails().get("reason"));
    }
}
