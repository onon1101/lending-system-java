package onon1101.lendingsystem.order.manual.web;

import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.application.idempotency.*;
import org.springframework.security.access.AccessDeniedException;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.stream.Stream;
import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.web.exception.GlobalExceptionHandler;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class CreateManualLoanControllerTest {
    private static final String KEY = "manual-loan-test-key";
    private static final Instant START = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-21T08:00:00Z");
    private final ExternalIdCodec ids = mock(ExternalIdCodec.class);
    private final CreateManualLoanWebMapper mapper = new CreateManualLoanWebMapper(ids);
    private final CreateManualLoanRequest request =
            new CreateManualLoanRequest("item-token", "borrower-token", START, null, "含電池及充電器");
    private final CreateManualLoanResult result = new CreateManualLoanResult(
            900L, ItemId.of(100), BorrowerRefId.of(200), BorrowerNameSnapshot.of("王小明"),
            ItemNameSnapshot.of("相機"), LoanSource.MANUAL, LoanStatus.BORROWED, START, null, NOW);

    @BeforeEach
    void setUp() {
        when(ids.decode(Resource.ITEM, "item-token")).thenReturn(100L);
        when(ids.decode(Resource.BORROWER, "borrower-token")).thenReturn(200L);
        when(ids.encode(Resource.LOAN, 900L)).thenReturn("order-token");
        when(ids.encode(Resource.ITEM, 100L)).thenReturn("item-token");
        when(ids.encode(Resource.BORROWER, 200L)).thenReturn("borrower-token");
    }

    private final CreateManualLoanUseCase useCase = mock(CreateManualLoanUseCase.class);
    private final WebTestClient client = WebTestClient
            .bindToController(new CreateManualLoanController(useCase, mapper))
            .controllerAdvice(new GlobalExceptionHandler()).build();

    private WebTestClient.ResponseSpec post(Object body) {
        return postWithKey(KEY, body);
    }

    private WebTestClient.ResponseSpec postWithKey(String key, Object body) {
        var http = client.post().uri("/api/v1/orders/manual").contentType(MediaType.APPLICATION_JSON);
        if (key != null) {
            http.header("Idempotency-Key", key);
        }
        return http.bodyValue(body).exchange();
    }

    private void mockSuccess() {
        when(useCase.execute(any())).thenReturn(Mono.just(Result.success(result)));
    }

    private void failure(WebTestClient.ResponseSpec response, int status, String code) {
        response.expectStatus().isEqualTo(status).expectBody()
                .jsonPath("$.code").isEqualTo(status)
                .jsonPath("$.isSuccess").isEqualTo(false)
                .jsonPath("$.errorCode").isEqualTo(code)
                .jsonPath("$.data").doesNotExist();
    }

    static Stream<Arguments> errors() {
        return Stream.of(
                Arguments.of(CreateManualLoanDomainError.itemNotFound(), 404),
                Arguments.of(CreateManualLoanDomainError.borrowerNotFound(), 404),
                Arguments.of(CreateManualLoanDomainError.itemUnavailable(), 409),
                Arguments.of(CreateManualLoanDomainError.activeLoanExists(), 409),
                Arguments.of(CreateManualLoanDomainError.historyOverlap(), 409),
                Arguments.of(CreateManualLoanDomainError.borrowedAtInFuture(), 400),
                Arguments.of(CreateManualLoanDomainError.noteTooLong(), 400));
    }

    @ParameterizedTest
    @MethodSource("errors")
    void mapsBusinessErrors(CreateManualLoanDomainError error, int status) {
        when(useCase.execute(any())).thenReturn(Mono.just(Result.failure(error)));
        failure(post(request), status, error.code());
    }

    @Test
    void createsLoan() {
        mockSuccess();
        post(request).expectStatus().isCreated().expectBody()
                .jsonPath("$.code").isEqualTo(201)
                .jsonPath("$.isSuccess").isEqualTo(true)
                .jsonPath("$.data.orderId").isEqualTo("order-token")
                .jsonPath("$.data.itemId").isEqualTo("item-token")
                .jsonPath("$.data.borrowerId").isEqualTo("borrower-token")
                .jsonPath("$.data.borrowerNameSnapshot").isEqualTo("王小明")
                .jsonPath("$.data.itemNameSnapshot").isEqualTo("相機")
                .jsonPath("$.data.source").isEqualTo("manual")
                .jsonPath("$.data.status").isEqualTo("borrowed")
                .jsonPath("$.data.borrowedAt").isEqualTo("2026-12-20T10:00:00Z")
                .jsonPath("$.data.createdAt").isEqualTo("2026-12-21T08:00:00Z");
    }

    @Test
    void sendsDecodedCommand() {
        mockSuccess();
        post(request).expectStatus().isCreated();
        verify(useCase).execute(new CreateManualLoanCommand(KEY,
                ItemId.of(100), BorrowerRefId.of(200), START, null, "含電池及充電器"));
    }

    @Test
    void optionalFields() {
        mockSuccess();
        post("""
                {"itemId":"item-token","borrowerId":"borrower-token"}
                """).expectStatus().isCreated();
        verify(useCase).execute(new CreateManualLoanCommand(KEY, ItemId.of(100), BorrowerRefId.of(200), null, null, null));
    }

    @Test
    void hidesPrivateFields() {
        mockSuccess();
        var body = post(request).expectStatus().isCreated().expectBody();
        for (String field : new String[]{"lenderId", "borrowerUserId", "borrowerRefId", "manualNote", "note", "requestNote"}) {
            body.jsonPath("$.data." + field).doesNotHaveJsonPath();
        }
    }

    @Test
    void rejectsMissingItem() {
        failure(post("{\"borrowerId\":\"token\"}"),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsBlankItem() {
        failure(post(new CreateManualLoanRequest("   ", "borrower-token", null, null, null)),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsOversizedItem() {
        failure(post(new CreateManualLoanRequest("a".repeat(65), "borrower-token", null, null, null)),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsMissingBorrower() {
        failure(post("{\"itemId\":\"token\"}"),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsBlankBorrower() {
        failure(post(new CreateManualLoanRequest("item-token", "   ", null, null, null)),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsOversizedBorrower() {
        failure(post(new CreateManualLoanRequest("item-token", "a".repeat(65), null, null, null)),
                400, "Validation.InvalidRequest");
        verifyNoInteractions(useCase);
    }

    @Test
    void badTime() {
        failure(post("""
                {"itemId":"item-token","borrowerId":"borrower-token","borrowedAt":"invalid-date"}
                """), 400, "Request.MalformedBody");
        verifyNoInteractions(useCase);
    }

    @Test
    void badJson() {
        failure(post("{ invalid-json }"), 400, "Request.MalformedBody");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsInvalidItem() {
        when(ids.decode(Resource.ITEM, "item-token"))
                .thenThrow(new InvalidExternalIdException());
        failure(post(request), 400, "INVALID_EXTERNAL_ID");
        verifyNoInteractions(useCase);
    }

    @Test
    void rejectsInvalidBorrower() {
        when(ids.decode(Resource.BORROWER, "borrower-token"))
                .thenThrow(new InvalidExternalIdException());
        failure(post(request), 400, "INVALID_EXTERNAL_ID");
        verifyNoInteractions(useCase);
    }

    @Test
    void databaseUnavailable() {
        when(useCase.execute(any())).thenReturn(Mono.error(new DataAccessResourceFailureException("Unavailable")));
        failure(post(request), 503, "Database.Unavailable");
    }

    @Test
    void unexpectedError() {
        when(useCase.execute(any())).thenReturn(Mono.error(new IllegalStateException("Unexpected")));
        failure(post(request), 500, "System.InternalServerError");
    }

    static Stream<String> invalidKeys() {
        return Stream.of(null, "   ", "a".repeat(129), "invalid/key");
    }

    @ParameterizedTest
    @MethodSource("invalidKeys")
    void rejectsInvalidHeader(String key) {
        failure(postWithKey(key, request), 400, "Idempotency.InvalidKey");
        verifyNoInteractions(useCase);
    }

    @Test
    void acceptsMaximumKey() {
        mockSuccess();
        postWithKey("a".repeat(128), request).expectStatus().isCreated();
    }

    @Test
    void acceptsUuidKey() {
        mockSuccess();
        postWithKey(java.util.UUID.randomUUID().toString(), request).expectStatus().isCreated();
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(
                Arguments.of(new IdempotencyConflictException(), 409, "Idempotency.KeyReusedWithDifferentRequest"),
                Arguments.of(new IdempotencyInProgressException(), 409, "Idempotency.RequestInProgress"),
                Arguments.of(new AccessDeniedException("Denied"), 403, "Authorization.AccessDenied"));
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void mapsException(RuntimeException exception, int status, String code) {
        when(useCase.execute(any())).thenReturn(Mono.error(exception));
        failure(post(request), status, code);
    }
}
