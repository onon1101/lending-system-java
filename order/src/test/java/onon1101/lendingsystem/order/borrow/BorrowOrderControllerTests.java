package onon1101.lendingsystem.order.borrow;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.order.borrow.error.BorrowOrderDomainError;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

class BorrowOrderControllerTests {
    private final BorrowOrderService service = mock(BorrowOrderService.class);
    private final WebTestClient client =
            WebTestClient.bindToController(new BorrowOrderController(service))
                    .controllerAdvice(new GlobalExceptionHandler())
                    .build();
    private final String orderId = UUID.randomUUID().toString();
    private final String uri = "/api/v1/orders/" + orderId + "/borrow";

    @Test
    void postWithoutBodySucceeds() {
        when(service.borrow(new BorrowOrderCommand(orderId)))
                .thenReturn(
                        Mono.just(
                                Result.success(
                                        new BorrowOrderResult(
                                                orderId,
                                                "borrowed",
                                                Instant.parse("2026-10-13T04:00:00Z")))));
        client.post().uri(uri).exchange().expectStatus().isOk();
        verify(service).borrow(new BorrowOrderCommand(orderId));
    }

    @Test
    void inaccessibleOrderReturnsNotFound() {
        when(service.borrow(new BorrowOrderCommand(orderId)))
                .thenReturn(Mono.just(Result.failure(BorrowOrderDomainError.notFound())));
        client.post().uri(uri).exchange().expectStatus().isNotFound();
    }

    @Test
    void invalidStatusReturnsConflict() {
        when(service.borrow(new BorrowOrderCommand(orderId)))
                .thenReturn(Mono.just(Result.failure(BorrowOrderDomainError.invalidStatus())));
        client.post().uri(uri).exchange().expectStatus().isEqualTo(409);
    }

    @Test
    void malformedOrderIdReturnsBadRequest() {
        when(service.borrow(new BorrowOrderCommand("invalid-id")))
                .thenReturn(Mono.error(new InvalidExternalIdException()));
        client.post()
                .uri("/api/v1/orders/invalid-id/borrow")
                .exchange()
                .expectStatus()
                .isBadRequest();
    }
}
