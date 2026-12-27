package onon1101.lendingsystem.order.borrow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import onon1101.lendingsystem.order.borrow.port.*;
import onon1101.lendingsystem.order.domain.*;
import org.springframework.transaction.ReactiveTransaction;
import org.springframework.transaction.reactive.TransactionCallback;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import java.time.Instant;
import java.util.UUID;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class BorrowOrderServiceTests {
    private final BorrowOrderReader reader = mock(BorrowOrderReader.class);
    private final BorrowOrderWriter writer = mock(BorrowOrderWriter.class);
    private final PermissionChecker users = mock(PermissionChecker.class);
    private final IClock clock = mock(IClock.class);
    private final String orderId = UUID.randomUUID().toString();
    private final Instant now = Instant.parse("2026-10-13T04:00:00Z");
    private final LenderId lender = LenderId.of(10);
    private final BorrowerUserId requester = BorrowerUserId.of(11);
    private final BorrowerResolver resolver = mock(BorrowerResolver.class);
    private final TransactionalOperator tx = mock(TransactionalOperator.class);
    private final ReactiveTransaction status = mock(ReactiveTransaction.class);
    private final BorrowerReference ref = new BorrowerReference(
            BorrowerRefId.of(101), BorrowerNameSnapshot.of("大衛"));
    private final BorrowOrderWriter.BorrowTransition transition = new BorrowOrderWriter.BorrowTransition(
            30, lender, 20, requester, ref.borrowerRefId(), ref.nameSnapshot(), now);
    private final BorrowOrderService service =
            new BorrowOrderService(reader, writer, resolver, users, clock, tx);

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
        when(tx.execute(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> {
            TransactionCallback<?> action = invocation.getArgument(0);
            return Flux.from(action.doInTransaction(status));
        });
        when(resolver.resolve(lender, requester)).thenReturn(Mono.just(ref));
        when(clock.now()).thenReturn(now);
        when(reader.lockItemForOrder(orderId, lender))
                .thenReturn(Mono.just(new BorrowOrderReader.OrderItem(20L, lender, "available")));
        order("approved");
        when(writer.borrow(transition)).thenReturn(Mono.just(true));
    }

    private void order(String status) {
        when(reader.findOrderForUpdate(orderId, lender, 20L))
                .thenReturn(
                        Mono.just(
                                new BorrowOrderReader.LockedOrder(
                                        30L, requester, status, now.minusSeconds(100), now.minusSeconds(50), now.minusSeconds(10))));
    }

    private Result<BorrowOrderResult> execute() {
        return service.borrow(new BorrowOrderCommand(orderId)).block();
    }

    @Test
    void transitionsAllowedOrder() {
        Result<BorrowOrderResult> result = execute();
        assertTrue(result.isSuccess());
        assertEquals("borrowed", result.match(BorrowOrderResult::status, code -> code));
        verify(resolver).resolve(lender, requester);
        verify(writer).borrow(transition);
    }

    @Test
    void inaccessibleOrderIsNotFound() {
        when(reader.lockItemForOrder(orderId, lender)).thenReturn(Mono.empty());
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer, resolver);
    }

    @Test
    void missingLockedOrderIsNotFound() {
        when(reader.findOrderForUpdate(orderId, lender, 20L)).thenReturn(Mono.empty());
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer, resolver);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pending", "rejected", "cancelled", "borrowed", "returned"})
    void invalidStatusDoesNotWrite(String invalid) {
        order(invalid);
        assertEquals("Order.InvalidStatus", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer, resolver);
    }

    @Test
    void failedConditionalUpdateIsConflict() {
        when(writer.borrow(transition)).thenReturn(Mono.just(false));
        assertEquals("Order.InvalidStatus", execute().match(value -> "success", code -> code));
        verify(status).setRollbackOnly();
    }

    @Test
    void emptyResolutionStopsWrite() {
        when(resolver.resolve(lender, requester)).thenReturn(Mono.empty());
        assertThrows(IllegalStateException.class, this::execute);
        verifyNoInteractions(writer);
    }

    @Test
    void failedResolutionStopsWrite() {
        when(resolver.resolve(lender, requester)).thenReturn(Mono.error(new IllegalStateException()));
        assertThrows(IllegalStateException.class, this::execute);
        verifyNoInteractions(writer);
    }

    @Test
    void databaseFailureRemainsAnError() {
        IllegalStateException failure = new IllegalStateException("database unavailable");
        when(writer.borrow(transition)).thenReturn(Mono.error(failure));
        assertSame(failure, assertThrows(IllegalStateException.class, this::execute));
    }

    @Test
    void nonOwnerCannotOperateOrder() {
        when(reader.lockItemForOrder(orderId, lender))
                .thenReturn(Mono.just(new BorrowOrderReader.OrderItem(20L, LenderId.of(99), "available")));
        assertEquals("Order.NotFound", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer, resolver);
    }

    @Test
    void unavailableItemCannotBeHandedOver() {
        when(reader.lockItemForOrder(orderId, lender))
                .thenReturn(Mono.just(new BorrowOrderReader.OrderItem(20L, lender, "archived")));
        assertEquals("Order.ItemUnavailable", execute().match(value -> "success", code -> code));
        verifyNoInteractions(writer, resolver);
    }
}
