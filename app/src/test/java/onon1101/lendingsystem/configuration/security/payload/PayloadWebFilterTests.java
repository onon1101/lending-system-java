package onon1101.lendingsystem.configuration.security.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.RSAEncrypter;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import onon1101.lendingsystem.infrastructure.cache.redis.RedisKeyFactory;
import onon1101.lendingsystem.web.exception.GlobalExceptionHandler;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class PayloadWebFilterTests {
    private static final RSAKey KEY = key();
    private static final byte[] RESPONSE_KEY = new byte[32];
    private final ObjectMapper mapper = new ObjectMapper();
    private final ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ReactiveValueOperations<String, String> values =
            mock(ReactiveValueOperations.class);

    @TempDir Path directory;
    private Path keyFile;
    private WebTestClient http;

    private static RSAKey key() {
        try {
            return new RSAKeyGenerator(3072).keyID(UUID.randomUUID().toString()).generate();
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    @BeforeEach
    void setup() throws Exception {
        keyFile = directory.resolve("private.jwk");
        Files.writeString(keyFile, KEY.toJSONString());
        when(redis.opsForValue()).thenReturn(values);
        Set<String> used = ConcurrentHashMap.newKeySet();
        when(values.setIfAbsent(anyString(), eq("1"), eq(Duration.ofSeconds(120))))
                .thenAnswer(call -> Mono.fromSupplier(() -> used.add(call.getArgument(0))));
        http = client(transport(true, "production", ""));
    }

    private PayloadTransport transport(boolean enabled, String profile, String previous)
            throws Exception {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return new PayloadTransport(
                enabled,
                keyFile.toString(),
                previous,
                8 * 1024 * 1024,
                16 * 1024 * 1024,
                environment,
                redis,
                new RedisKeyFactory(),
                mapper);
    }

    private WebTestClient client(PayloadTransport transport) {
        var security =
                org.springframework.security.config.web.server.ServerHttpSecurity.http()
                        .csrf(csrf -> csrf.disable())
                        .authorizeExchange(
                                auth ->
                                        auth.pathMatchers("/api/v1/test/unauthorized")
                                                .authenticated()
                                                .anyExchange()
                                                .permitAll())
                        .oauth2ResourceServer(
                                resource ->
                                        resource.jwt(
                                                jwt ->
                                                        jwt.jwtDecoder(
                                                                token ->
                                                                        Mono.error(
                                                                                new org
                                                                                        .springframework
                                                                                        .security
                                                                                        .oauth2.jwt
                                                                                        .BadJwtException(
                                                                                        "Invalid test token")))))
                        .build();
        return WebTestClient.bindToController(
                        new TestController(), new PayloadConfigurationController(transport))
                .controllerAdvice(new GlobalExceptionHandler())
                .webFilter(
                        new PayloadWebFilter(
                                transport,
                                mapper,
                                org.springframework.http.codec.ServerCodecConfigurer.create()),
                        new org.springframework.security.web.server.WebFilterChainProxy(security))
                .configureClient()
                .responseTimeout(Duration.ofSeconds(15))
                .build();
    }

    private String wire(
            String method,
            String target,
            String contentType,
            String body,
            long issuedAt,
            String authorization,
            String idempotencyKey,
            RSAKey key)
            throws Exception {
        var envelope =
                new PayloadTransport.Envelope(
                        UUID.randomUUID().toString(),
                        issuedAt,
                        method,
                        target,
                        authorization,
                        idempotencyKey,
                        Base64.getUrlEncoder().withoutPadding().encodeToString(RESPONSE_KEY),
                        contentType,
                        Base64.getUrlEncoder()
                                .withoutPadding()
                                .encodeToString(body.getBytes(StandardCharsets.UTF_8)));
        JWEObject jwe =
                new JWEObject(
                        new JWEHeader.Builder(JWEAlgorithm.RSA_OAEP_256, EncryptionMethod.A256GCM)
                                .type(new JOSEObjectType("lending-request+jwe"))
                                .keyID(key.getKeyID())
                                .build(),
                        new Payload(mapper.writeValueAsString(envelope)));
        jwe.encrypt(new RSAEncrypter(key.toPublicJWK()));
        return jwe.serialize();
    }

    private String wire(String method, String target, String body) throws Exception {
        return wire(
                method,
                target,
                body.isEmpty() ? null : "application/json",
                body,
                Instant.now().getEpochSecond(),
                "",
                "",
                KEY);
    }

    private JsonNode decrypted(WebTestClient.ResponseSpec response, int status) throws Exception {
        String wire =
                response.expectStatus()
                        .isEqualTo(status)
                        .expectHeader()
                        .contentType(PayloadTransport.JOSE)
                        .expectHeader()
                        .valueEquals("Cache-Control", "no-store")
                        .expectBody(String.class)
                        .returnResult()
                        .getResponseBody();
        JWEObject jwe = JWEObject.parse(wire);
        assertThat(jwe.getHeader().getAlgorithm()).isEqualTo(JWEAlgorithm.DIR);
        jwe.decrypt(new DirectDecrypter(RESPONSE_KEY));
        JsonNode envelope = mapper.readTree(jwe.getPayload().toString());
        assertThat(envelope.get("status").asInt()).isEqualTo(status);
        byte[] body = Base64.getUrlDecoder().decode(envelope.get("body").asText());
        return body.length == 0 ? mapper.nullNode() : mapper.readTree(body);
    }

    @Test
    void bootstrapOnlyExposesPublicKey() {
        http.get()
                .uri(PayloadTransport.CONFIG_PATH)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.enabled")
                .isEqualTo(true)
                .jsonPath("$.kid")
                .isEqualTo(KEY.getKeyID())
                .jsonPath("$.jwk.d")
                .doesNotExist();
    }

    @Test
    void rejectsPlaintextInProduction() {
        http.post()
                .uri("/api/v1/test")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"secret\"}")
                .exchange()
                .expectStatus()
                .isEqualTo(415);
        http.get().uri("/api/v1/test").exchange().expectStatus().isBadRequest();
    }

    @Test
    void decryptsJsonAndPreservesDtoValidationAndBusinessErrors() throws Exception {
        assertThat(
                        decrypted(
                                        http.post()
                                                .uri("/api/v1/test")
                                                .contentType(PayloadTransport.JOSE)
                                                .bodyValue(
                                                        wire(
                                                                "POST",
                                                                "/api/v1/test",
                                                                "{\"name\":\"secret\"}"))
                                                .exchange(),
                                        201)
                                .get("data")
                                .get("name")
                                .asText())
                .isEqualTo("secret");
        assertThat(
                        decrypted(
                                        http.post()
                                                .uri("/api/v1/test")
                                                .contentType(PayloadTransport.JOSE)
                                                .bodyValue(
                                                        wire(
                                                                "POST",
                                                                "/api/v1/test",
                                                                "{\"name\":\"\"}"))
                                                .exchange(),
                                        400)
                                .get("errorCode")
                                .asText())
                .isEqualTo("Validation.InvalidRequest");
        assertThat(
                        decrypted(
                                        http.get()
                                                .uri("/api/v1/test/conflict")
                                                .header(
                                                        PayloadTransport.ENVELOPE_HEADER,
                                                        wire("GET", "/api/v1/test/conflict", ""))
                                                .exchange(),
                                        409)
                                .get("errorCode")
                                .asText())
                .isEqualTo("Business.Conflict");
    }

    @Test
    void encryptsGetResponsesAndAuthenticationFailures() throws Exception {
        JsonNode body =
                decrypted(
                        http.get()
                                .uri("/api/v1/test?name=alice")
                                .header(
                                        PayloadTransport.ENVELOPE_HEADER,
                                        wire("GET", "/api/v1/test?name=alice", ""))
                                .exchange(),
                        200);
        assertThat(body.get("data").asText()).isEqualTo("alice");
        assertThat(
                        decrypted(
                                        http.get()
                                                .uri("/api/v1/test/unauthorized")
                                                .header(
                                                        PayloadTransport.ENVELOPE_HEADER,
                                                        wire(
                                                                "GET",
                                                                "/api/v1/test/unauthorized",
                                                                ""))
                                                .exchange(),
                                        401)
                                .isNull())
                .isTrue();
    }

    @Test
    void encryptsInvalidJwtRejectionsFromSpringSecurity() throws Exception {
        String wire =
                wire(
                        "GET",
                        "/api/v1/test/unauthorized",
                        null,
                        "",
                        Instant.now().getEpochSecond(),
                        "Bearer invalid",
                        "",
                        KEY);
        decrypted(
                http.get()
                        .uri("/api/v1/test/unauthorized")
                        .header("Authorization", "Bearer invalid")
                        .header(PayloadTransport.ENVELOPE_HEADER, wire)
                        .exchange(),
                401);
    }

    @Test
    void enforcesWireAndPlaintextLimits() throws Exception {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("production");
        http =
                client(
                        new PayloadTransport(
                                true,
                                keyFile.toString(),
                                "",
                                1024,
                                4096,
                                environment,
                                redis,
                                new RedisKeyFactory(),
                                mapper));
        http.post()
                .uri("/api/v1/test")
                .contentType(PayloadTransport.JOSE)
                .bodyValue("x".repeat(4097))
                .exchange()
                .expectStatus()
                .isEqualTo(413);
        http.post()
                .uri("/api/v1/test")
                .contentType(PayloadTransport.JOSE)
                .bodyValue(wire("POST", "/api/v1/test", "x".repeat(1025)))
                .exchange()
                .expectStatus()
                .isEqualTo(413);
    }

    @Test
    void rejectsReplayAndFailsClosedWhenRedisIsUnavailable() throws Exception {
        String wire = wire("GET", "/api/v1/test", "");
        decrypted(
                http.get()
                        .uri("/api/v1/test")
                        .header(PayloadTransport.ENVELOPE_HEADER, wire)
                        .exchange(),
                200);
        assertThat(
                        decrypted(
                                        http.get()
                                                .uri("/api/v1/test")
                                                .header(PayloadTransport.ENVELOPE_HEADER, wire)
                                                .exchange(),
                                        409)
                                .get("errorCode")
                                .asText())
                .isEqualTo("Payload.Replayed");
        verify(values, org.mockito.Mockito.times(2))
                .setIfAbsent(anyString(), eq("1"), eq(Duration.ofSeconds(120)));
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(Mono.error(new IllegalStateException("unavailable")));
        assertThat(
                        decrypted(
                                        http.get()
                                                .uri("/api/v1/test")
                                                .header(
                                                        PayloadTransport.ENVELOPE_HEADER,
                                                        wire("GET", "/api/v1/test", ""))
                                                .exchange(),
                                        503)
                                .get("errorCode")
                                .asText())
                .isEqualTo("Payload.Unavailable");
    }

    @Test
    void rejectsExpiredRequestsAndMismatchedBinding() throws Exception {
        String expired =
                wire(
                        "GET",
                        "/api/v1/test",
                        null,
                        "",
                        Instant.now().getEpochSecond() - 61,
                        "",
                        "",
                        KEY);
        http.get()
                .uri("/api/v1/test")
                .header(PayloadTransport.ENVELOPE_HEADER, expired)
                .exchange()
                .expectStatus()
                .isBadRequest();
        http.get()
                .uri("/api/v1/test?name=bob")
                .header(
                        PayloadTransport.ENVELOPE_HEADER,
                        wire("GET", "/api/v1/test?name=alice", ""))
                .exchange()
                .expectStatus()
                .isBadRequest();
        String bound =
                wire(
                        "POST",
                        "/api/v1/test",
                        "application/json",
                        "{}",
                        Instant.now().getEpochSecond(),
                        "Bearer one",
                        "key-one",
                        KEY);
        http.post()
                .uri("/api/v1/test")
                .contentType(PayloadTransport.JOSE)
                .header("Authorization", "Bearer two")
                .header("Idempotency-Key", "key-one")
                .bodyValue(bound)
                .exchange()
                .expectStatus()
                .isBadRequest();
        http.post()
                .uri("/api/v1/test")
                .contentType(PayloadTransport.JOSE)
                .header("Authorization", "Bearer one")
                .header("Idempotency-Key", "key-two")
                .bodyValue(bound)
                .exchange()
                .expectStatus()
                .isBadRequest();
    }

    @Test
    void restoresMultipartBoundaryAndBytes() throws Exception {
        String multipart =
                "--sample\r\nContent-Disposition: form-data; name=\"file\"; filename=\"cover.txt\"\r\nContent-Type: text/plain\r\n\r\nsecret-file\r\n--sample--\r\n";
        String wire =
                wire(
                        "POST",
                        "/api/v1/test/upload",
                        "multipart/form-data; boundary=sample",
                        multipart,
                        Instant.now().getEpochSecond(),
                        "",
                        "",
                        KEY);
        assertThat(
                        decrypted(
                                        http.post()
                                                .uri("/api/v1/test/upload")
                                                .contentType(PayloadTransport.JOSE)
                                                .bodyValue(wire)
                                                .exchange(),
                                        200)
                                .get("data")
                                .asText())
                .isEqualTo("secret-file");
    }

    @Test
    void supportsPreviousKeysDuringRotation() throws Exception {
        RSAKey previous = key();
        Path previousFile = directory.resolve("previous.jwk");
        Files.writeString(previousFile, previous.toJSONString());
        http = client(transport(true, "production", previousFile.toString()));
        String wire =
                wire(
                        "GET",
                        "/api/v1/test",
                        null,
                        "",
                        Instant.now().getEpochSecond(),
                        "",
                        "",
                        previous);
        decrypted(
                http.get()
                        .uri("/api/v1/test")
                        .header(PayloadTransport.ENVELOPE_HEADER, wire)
                        .exchange(),
                200);
    }

    @Test
    void onlyDevAndTestMayDisableEncryption() throws Exception {
        assertThatThrownBy(() -> transport(false, "production", ""))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> transport(false, "prod", ""))
                .isInstanceOf(IllegalStateException.class);
        http = client(transport(false, "dev", ""));
        http.get()
                .uri("/api/v1/test")
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_JSON);
    }

    @RestController
    static class TestController {
        @GetMapping("/api/v1/test")
        ApiResponse<String> get(@RequestParam(defaultValue = "default") String name) {
            return ApiResponse.success(HttpStatus.OK, name);
        }

        @PostMapping("/api/v1/test")
        ResponseEntity<ApiResponse<TestBody>> post(@Valid @RequestBody TestBody body) {
            return ResponseEntity.status(201).body(ApiResponse.success(HttpStatus.CREATED, body));
        }

        @GetMapping("/api/v1/test/conflict")
        ResponseEntity<ApiResponse<Void>> conflict() {
            return ResponseEntity.status(409)
                    .body(ApiResponse.failure(HttpStatus.CONFLICT, "Business.Conflict"));
        }

        @PostMapping(value = "/api/v1/test/upload", consumes = "multipart/form-data")
        Mono<ApiResponse<String>> upload(@RequestPart("file") FilePart file) {
            return org.springframework.core.io.buffer.DataBufferUtils.join(file.content())
                    .map(
                            buffer -> {
                                try {
                                    return ApiResponse.success(
                                            HttpStatus.OK, buffer.toString(StandardCharsets.UTF_8));
                                } finally {
                                    org.springframework.core.io.buffer.DataBufferUtils.release(
                                            buffer);
                                }
                            });
        }
    }

    record TestBody(@NotBlank String name) {}
}
