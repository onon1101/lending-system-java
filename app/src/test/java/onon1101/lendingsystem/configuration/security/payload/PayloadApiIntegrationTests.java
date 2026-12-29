package onon1101.lendingsystem.configuration.security.payload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

/**
 * Exercises the real application's SecurityConfiguration, public matcher, validation and advice.
 */
@ActiveProfiles("test")
@TestPropertySource("classpath:payload-test-defaults.properties")
@AutoConfigureWebTestClient
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PayloadApiIntegrationTests {
    private static final RSAKey KEY;
    private static final Path KEY_FILE;
    private static final byte[] RESPONSE_KEY = new byte[32];

    static {
        try {
            KEY = new RSAKeyGenerator(3072).keyID("integration-test-only").generate();
            KEY_FILE = Files.createTempFile("lending-payload-test-", ".jwk");
            Files.writeString(KEY_FILE, KEY.toJSONString());
        } catch (Exception error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    @Autowired WebTestClient http;
    @Autowired ObjectMapper mapper;
    @MockitoBean ReactiveStringRedisTemplate redis;

    @DynamicPropertySource
    static void encryptedTransport(DynamicPropertyRegistry registry) {
        registry.add("lending.payload.enabled", () -> true);
        registry.add("lending.payload.private-jwk-file", () -> KEY_FILE.toString());
        registry.add(
                "spring.r2dbc.url",
                () -> "r2dbc:h2:mem:///payload_api_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
    }

    @AfterAll
    static void cleanupKey() throws Exception {
        Files.deleteIfExists(KEY_FILE);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void redisAvailable() {
        ReactiveValueOperations<String, String> values = mock(ReactiveValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(Mono.just(true));
    }

    private String wire(String method, String path, String body) throws Exception {
        var envelope =
                new PayloadTransport.Envelope(
                        UUID.randomUUID().toString(),
                        Instant.now().getEpochSecond(),
                        method,
                        path,
                        "",
                        "",
                        Base64.getUrlEncoder().withoutPadding().encodeToString(RESPONSE_KEY),
                        body.isEmpty() ? null : "application/json",
                        Base64.getUrlEncoder()
                                .withoutPadding()
                                .encodeToString(
                                        body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        JWEObject jwe =
                new JWEObject(
                        new JWEHeader.Builder(JWEAlgorithm.RSA_OAEP_256, EncryptionMethod.A256GCM)
                                .type(new JOSEObjectType("lending-request+jwe"))
                                .keyID(KEY.getKeyID())
                                .build(),
                        new Payload(mapper.writeValueAsString(envelope)));
        jwe.encrypt(new RSAEncrypter(KEY.toPublicJWK()));
        return jwe.serialize();
    }

    @Test
    void bootstrapIsPublicAndPlaintextBusinessRequestsAreRejected() {
        http.get()
                .uri(PayloadTransport.CONFIG_PATH)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.enabled")
                .isEqualTo(true)
                .jsonPath("$.jwk.d")
                .doesNotExist();
        http.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus()
                .isEqualTo(415);
    }

    @Test
    void encryptedPublicLoginReachesExistingDtoValidationAndErrorAdvice() throws Exception {
        String encrypted =
                http.post()
                        .uri("/api/v1/auth/login")
                        .contentType(PayloadTransport.JOSE)
                        .bodyValue(
                                wire(
                                        "POST",
                                        "/api/v1/auth/login",
                                        "{\"username\":\"\",\"password\":\"test\"}"))
                        .exchange()
                        .expectStatus()
                        .isBadRequest()
                        .expectHeader()
                        .contentType(PayloadTransport.JOSE)
                        .expectBody(String.class)
                        .returnResult()
                        .getResponseBody();
        JWEObject jwe = JWEObject.parse(encrypted);
        jwe.decrypt(new DirectDecrypter(RESPONSE_KEY));
        var envelope = mapper.readTree(jwe.getPayload().toString());
        var api = mapper.readTree(Base64.getUrlDecoder().decode(envelope.get("body").asText()));
        assertThat(api.get("errorCode").asText()).isEqualTo("Validation.InvalidRequest");
    }

    @Test
    void encryptedProtectedGetStillRequiresAuthentication() throws Exception {
        String encrypted =
                http.get()
                        .uri("/api/v1/user/whoami")
                        .header(
                                PayloadTransport.ENVELOPE_HEADER,
                                wire("GET", "/api/v1/user/whoami", ""))
                        .exchange()
                        .expectStatus()
                        .isUnauthorized()
                        .expectHeader()
                        .contentType(PayloadTransport.JOSE)
                        .expectBody(String.class)
                        .returnResult()
                        .getResponseBody();
        JWEObject jwe = JWEObject.parse(encrypted);
        jwe.decrypt(new DirectDecrypter(RESPONSE_KEY));
        assertThat(mapper.readTree(jwe.getPayload().toString()).get("status").asInt())
                .isEqualTo(401);
    }
}
