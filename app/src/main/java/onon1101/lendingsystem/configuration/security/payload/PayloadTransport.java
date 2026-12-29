package onon1101.lendingsystem.configuration.security.payload;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jose.crypto.RSADecrypter;
import com.nimbusds.jose.jwk.RSAKey;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import onon1101.lendingsystem.infrastructure.cache.redis.RedisKeyFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tools.jackson.databind.ObjectMapper;

/** Standard JWE transport. No plaintext payloads or encryption keys are stored in Redis. */
@Component
public class PayloadTransport {
    public static final String CONFIG_PATH = "/api/v1/security/payload-config";
    public static final String ENVELOPE_HEADER = "X-Payload-Envelope";
    public static final MediaType JOSE = MediaType.parseMediaType("application/jose");
    private static final JOSEObjectType REQUEST_TYPE = new JOSEObjectType("lending-request+jwe");
    private final boolean enabled;
    private final RSAKey activeKey;
    private final Map<String, RSAKey> decryptionKeys;
    private final ReactiveStringRedisTemplate redis;
    private final RedisKeyFactory keys;
    private final ObjectMapper mapper;
    private final int maxBodyBytes;
    private final int maxWireBytes;

    public PayloadTransport(
            @Value("${lending.payload.enabled:true}") boolean enabled,
            @Value("${lending.payload.private-jwk-file:}") String keyFile,
            @Value("${lending.payload.previous-private-jwk-files:}") String previousFiles,
            @Value("${lending.payload.max-body-bytes:8388608}") int maxBodyBytes,
            @Value("${lending.payload.max-wire-bytes:16777216}") int maxWireBytes,
            Environment environment,
            ReactiveStringRedisTemplate redis,
            RedisKeyFactory keys,
            ObjectMapper mapper)
            throws Exception {
        Set<String> profiles = Set.copyOf(Arrays.asList(environment.getActiveProfiles()));
        if (!enabled && !profiles.equals(Set.of("dev")) && !profiles.equals(Set.of("test"))) {
            throw new IllegalStateException(
                    "Payload encryption may only be disabled in dev or test");
        }
        if (maxBodyBytes < 1 || maxWireBytes < maxBodyBytes) {
            throw new IllegalStateException("Invalid payload size limits");
        }
        this.enabled = enabled;
        this.redis = redis;
        this.keys = keys;
        this.mapper = mapper;
        this.maxBodyBytes = maxBodyBytes;
        this.maxWireBytes = maxWireBytes;
        Map<String, RSAKey> loaded = new HashMap<>();
        this.activeKey = enabled ? loadKey(keyFile) : null;
        if (enabled) {
            loaded.put(activeKey.getKeyID(), activeKey);
            for (String previous : previousFiles.split(",")) {
                if (!previous.isBlank()) {
                    RSAKey key = loadKey(previous.trim());
                    if (loaded.putIfAbsent(key.getKeyID(), key) != null) {
                        throw new IllegalStateException("Duplicate payload key id");
                    }
                }
            }
        }
        this.decryptionKeys = Map.copyOf(loaded);
    }

    private static RSAKey loadKey(String file) throws Exception {
        if (file.isBlank()) {
            throw new IllegalStateException(
                    "PAYLOAD_PRIVATE_JWK_FILE is required when encryption is enabled");
        }
        RSAKey key = RSAKey.parse(Files.readString(Path.of(file)));
        if (!key.isPrivate()
                || key.size() < 3072
                || key.getKeyID() == null
                || key.getKeyID().isBlank()) {
            throw new IllegalStateException(
                    "A private RSA JWK with kid and >=3072 bits is required");
        }
        // Validate private-key conversion at startup rather than on the first request.
        key.toRSAPrivateKey();
        return key;
    }

    public boolean enabled() {
        return enabled;
    }

    public int maxBodyBytes() {
        return maxBodyBytes;
    }

    public int maxWireBytes() {
        return maxWireBytes;
    }

    public Map<String, Object> configuration() {
        if (!enabled) return Map.of("enabled", false);
        return Map.of(
                "enabled",
                true,
                "kid",
                activeKey.getKeyID(),
                "jwk",
                activeKey.toPublicJWK().toJSONObject(),
                "maxBodyBytes",
                maxBodyBytes,
                "maxWireBytes",
                maxWireBytes);
    }

    public Mono<Opened> open(String wire, ServerHttpRequest request) {
        return Mono.fromCallable(
                        () -> {
                            JWEObject jwe = JWEObject.parse(wire);
                            JWEHeader h = jwe.getHeader();
                            RSAKey key = decryptionKeys.get(h.getKeyID());
                            if (key == null
                                    || !JWEAlgorithm.RSA_OAEP_256.equals(h.getAlgorithm())
                                    || !EncryptionMethod.A256GCM.equals(h.getEncryptionMethod())
                                    || !REQUEST_TYPE.equals(h.getType())
                                    || h.getCompressionAlgorithm() != null
                                    || (h.getCriticalParams() != null
                                            && !h.getCriticalParams().isEmpty())) {
                                throw invalid();
                            }
                            jwe.decrypt(new RSADecrypter(key));
                            Envelope e =
                                    mapper.readValue(jwe.getPayload().toString(), Envelope.class);
                            String target = request.getURI().getRawPath();
                            if (request.getURI().getRawQuery() != null)
                                target += "?" + request.getURI().getRawQuery();
                            long now = Instant.now().getEpochSecond();
                            if (e.requestId() == null
                                    || !UUID.fromString(e.requestId())
                                            .toString()
                                            .equals(e.requestId())
                                    || !request.getMethod().name().equals(e.method())
                                    || !target.equals(e.target())
                                    || !Objects.equals(
                                            header(request, HttpHeaders.AUTHORIZATION),
                                            e.authorization())
                                    || !Objects.equals(
                                            header(request, "Idempotency-Key"), e.idempotencyKey())
                                    || e.issuedAt() < now - 60
                                    || e.issuedAt() > now + 10
                                    || e.body() == null
                                    || e.responseKey() == null) {
                                throw invalid();
                            }
                            byte[] responseKey = Base64.getUrlDecoder().decode(e.responseKey());
                            byte[] body = Base64.getUrlDecoder().decode(e.body());
                            if (responseKey.length != 32) throw invalid();
                            if (body.length > maxBodyBytes) {
                                throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE);
                            }
                            MediaType contentType = null;
                            if (e.contentType() != null) {
                                if (e.contentType().length() > 256
                                        || e.contentType().contains("\r")
                                        || e.contentType().contains("\n")) throw invalid();
                                contentType = MediaType.parseMediaType(e.contentType());
                                if (!MediaType.APPLICATION_JSON.isCompatibleWith(contentType)
                                        && !MediaType.MULTIPART_FORM_DATA.isCompatibleWith(
                                                contentType)) throw invalid();
                            }
                            if (body.length > 0 && contentType == null) throw invalid();
                            return new Opened(e.requestId(), responseKey, body, contentType);
                        })
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(
                        error -> !(error instanceof ResponseStatusException), error -> invalid());
    }

    private static String header(ServerHttpRequest request, String name) {
        String value = request.getHeaders().getFirst(name);
        return value == null ? "" : value;
    }

    public Mono<Void> claim(Opened opened) {
        return redis.opsForValue()
                .setIfAbsent(
                        keys.create("payload", "replay", opened.requestId()),
                        "1",
                        Duration.ofSeconds(120))
                .onErrorMap(
                        error ->
                                new ResponseStatusException(
                                        HttpStatus.SERVICE_UNAVAILABLE, "Payload.Unavailable"))
                .switchIfEmpty(
                        Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE)))
                .flatMap(
                        first ->
                                Boolean.TRUE.equals(first)
                                        ? Mono.empty()
                                        : Mono.error(
                                                new ResponseStatusException(
                                                        HttpStatus.CONFLICT, "Payload.Replayed")));
    }

    public Mono<byte[]> seal(Opened opened, int status, String contentType, byte[] body) {
        return Mono.fromCallable(
                        () -> {
                            var response =
                                    new ResponseEnvelope(
                                            opened.requestId(),
                                            status,
                                            contentType,
                                            Base64.getUrlEncoder()
                                                    .withoutPadding()
                                                    .encodeToString(body));
                            JWEObject jwe =
                                    new JWEObject(
                                            new JWEHeader.Builder(
                                                            JWEAlgorithm.DIR,
                                                            EncryptionMethod.A256GCM)
                                                    .type(
                                                            new JOSEObjectType(
                                                                    "lending-response+jwe"))
                                                    .build(),
                                            new Payload(mapper.writeValueAsString(response)));
                            jwe.encrypt(new DirectEncrypter(opened.responseKey()));
                            return jwe.serialize().getBytes(StandardCharsets.UTF_8);
                        })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payload.Invalid");
    }

    public record Envelope(
            String requestId,
            long issuedAt,
            String method,
            String target,
            String authorization,
            String idempotencyKey,
            String responseKey,
            String contentType,
            String body) {}

    public record Opened(
            String requestId, byte[] responseKey, byte[] body, MediaType contentType) {}

    public record ResponseEnvelope(String requestId, int status, String contentType, String body) {}
}
