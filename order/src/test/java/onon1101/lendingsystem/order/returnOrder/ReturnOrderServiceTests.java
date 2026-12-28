package onon1101.lendingsystem.order.returnOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class ReturnOrderServiceTests {
    private final ReturnOrderReader reader = mock(ReturnOrderReader.class);
    private final ReturnOrderWriter writer = mock(ReturnOrderWriter.class);
    private final PermissionChecker users = mock(PermissionChecker.class);
    private final IClock clock = mock(IClock.class);
    private final String orderId = UUID.randomUUID().toString();
    private final Instant now = Instant.parse("2026-10-13T04:00:00Z");
    private final ReturnOrderService service = new ReturnOrderService(reader, writer, users, clock);

    @BeforeEach
    void setUp() {
        when(users.require(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(
                        Mono.just(
                                new CurrentUserContext(
                                        10L,
                                        UUID.randomUUID().toString(),
                                        "user",
                                        "user@example.com",
                                        "active")));
        when(clock.now()).thenReturn(now);
        when(reader.lockItemForOrder(orderId, 10L))
                .thenReturn(Mono.just(new ReturnOrderReader.OrderItem(20L, 10L, "available")));
        order("borrowed");
        when(writer.returnOrder(30L, 10L, 20L, now)).thenReturn(Mono.just(true));
    }

    private void order(String status) {
        when(reader.findOrderForUpdate(orderId, 10L, 20L))
                .thenReturn(
                        Mono.just(
                                new ReturnOrderReader.LockedOrder(
                                        30L, status, now.minusSeconds(100), now.minusSeconds(10))));
    }

    private Result<ReturnOrderResult> execute() {
        return service.returnOrder(new ReturnOrderCommand(orderId)).block();
    }

    @Test
    void transitionsAllowedOrder() {
        Result<ReturnOrderResult> result = execute();
        assertTrue(result.isSuccess());
        assertEquals("returned", result.match(ReturnOrderResult::status, code -> code));
        verify(writer).returnOrder(30L, 10L, 20L, now);
    }

    @Test
    void inaccessibleOrderIsNotFound() {
        when(reader.lockItemForOrder(orderId, 10L)).thenReturn(Mono.empty());
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer);
    }

    @Test
    void missingLockedOrderIsNotFound() {
        when(reader.findOrderForUpdate(orderId, 10L, 20L)).thenReturn(Mono.empty());
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer);
    }

    @Test
    void invalidStatusDoesNotWrite() {
        order("returned");
        assertEquals("Order.InvalidStatus", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer);
    }

    @Test
    void failedConditionalUpdateIsConflict() {
        when(writer.returnOrder(30L, 10L, 20L, now)).thenReturn(Mono.just(false));
        assertEquals("Order.InvalidStatus", execute().match(value -> "success", code -> code));
    }

    @Test
    void databaseFailureRemainsAnError() {
        IllegalStateException failure = new IllegalStateException("database unavailable");
        when(writer.returnOrder(30L, 10L, 20L, now)).thenReturn(Mono.error(failure));
        assertSame(failure, assertThrows(IllegalStateException.class, this::execute));
    }

    @Test
    void nonOwnerCannotOperateOrder() {
        when(reader.lockItemForOrder(orderId, 10L))
                .thenReturn(Mono.just(new ReturnOrderReader.OrderItem(20L, 99L, "available")));
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer);
    }

    @Test
    void archivedItemCanStillBeReturned() {
        when(reader.lockItemForOrder(orderId, 10L))
                .thenReturn(Mono.just(new ReturnOrderReader.OrderItem(20L, 10L, "archived")));
        order("borrowed");
        assertTrue(execute().isSuccess());
    }

    private void locked(String status, Instant borrowed, Instant updated) {
        when(reader.findOrderForUpdate(orderId, 10L, 20L)).thenReturn(Mono.just(
                new ReturnOrderReader.LockedOrder(30L, status, borrowed, updated)));
    }

    @Test
    void returnsManualWithoutRequestTime() {
        locked("borrowed", now.minusSeconds(3600), now.minusSeconds(10));
        assertTrue(execute().isSuccess());
        verify(writer).returnOrder(30L, 10L, 20L, now);
    }

    @Test
    void respectsBorrowingTime() {
        var start = now.plusSeconds(60);
        locked("borrowed", start, now);
        when(writer.returnOrder(30L, 10L, 20L, start)).thenReturn(Mono.just(true));
        assertTrue(execute().isSuccess());
        verify(writer).returnOrder(30L, 10L, 20L, start);
    }

    @Test
    void respectsUpdateTime() {
        var update = now.plusSeconds(60);
        locked("borrowed", now, update);
        when(writer.returnOrder(30L, 10L, 20L, update)).thenReturn(Mono.just(true));
        assertTrue(execute().isSuccess());
        verify(writer).returnOrder(30L, 10L, 20L, update);
    }

    @Test
    void pendingDoesNotRequireBorrowedAt() {
        locked("pending", null, now);
        assertEquals("Order.InvalidStatus", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer);
    }

    @Test
    void rejectsCorruptBorrowedRecord() {
        locked("borrowed", null, now);
        assertThrows(NullPointerException.class, this::execute);
        verifyNoInteractions(writer);
    }
}
