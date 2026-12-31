package onon1101.lendingsystem.infrastructure.image;

import java.util.UUID;

import onon1101.lendingsystem.infrastructure.storage.rustfs.RustfsProperties;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
@ConditionalOnProperty(
        prefix = "lending.rustfs",
        name = "enabled",
        havingValue = "true")
public class ImageStorage {

    private final S3Client client;
    private final RustfsProperties properties;

    public ImageStorage(
            S3Client client,
            RustfsProperties properties) {

        this.client = client;
        this.properties = properties;
    }

    public Mono<String> upload(
            String itemId,
            byte[] bytes,
            String contentType) {

        return Mono.defer(() -> {

            String extension = extensionOf(contentType);

            String key = "items/"
                    + itemId
                    + "/"
                    + UUID.randomUUID()
                    + "."
                    + extension;

            return storeImage(key, bytes, contentType);
        });
    }

    public Mono<String> uploadAvatar(
            String publicUserId,
            ValidatedImage image) {

        return Mono.defer(() -> {

            if (!"image/webp".equals(image.contentType())) {
                return Mono.error(
                        new IllegalArgumentException(
                                "Avatar must be WebP"));
            }

            String key = "avatars/"
                    + publicUserId
                    + "/"
                    + UUID.randomUUID()
                    + ".webp";

            return storeImage(
                    key,
                    image.bytes(),
                    image.contentType());
        });
    }

    private Mono<String> storeImage(
            String key,
            byte[] bytes,
            String contentType) {

        return Mono.fromCallable(() -> {

                    var request = PutObjectRequest.builder()
                            .bucket(properties.bucket())
                            .key(key)
                            .contentType(contentType)
                            .build();

                    client.putObject(
                            request,
                            RequestBody.fromBytes(bytes));

                    return key;
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<String> previewUrl(String key) {

        return Mono.fromSupplier(
                () -> UriComponentsBuilder
                        .fromUriString(
                                properties.publicBaseUrl())
                        .pathSegment(key.split("/", -1))
                        .build()
                        .encode()
                        .toUriString());
    }

    public Mono<Void> delete(String key) {

        return Mono.fromRunnable(() -> {

                    var request = DeleteObjectRequest.builder()
                            .bucket(properties.bucket())
                            .key(key)
                            .build();

                    client.deleteObject(request);
                })
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    private static String extensionOf(String contentType) {

        return switch (contentType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";

            default -> throw new IllegalArgumentException(
                    "Unsupported image type");
        };
    }
}
