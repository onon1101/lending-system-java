package onon1101.lendingsystem.order.manual;

import static onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.function.Supplier;
import onon1101.lendingsystem.order.manual.idempotency.*;
import onon1101.lendingsystem.order.manual.error.ManualLoanRejectedException;
import onon1101.lendingsystem.application.idempotency.*;
import org.springframework.security.access.AccessDeniedException;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.port.*;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.shared.time.IClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.ReactiveTransaction;
import org.springframework.transaction.reactive.TransactionCallback;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class CreateManualLoanServiceTest {
    private static final String KEY = "manual-loan-test-key";
    private static final String PERMISSION = "order:manual:owned-item";
    private static final Instant NOW = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant START = Instant.parse("2026-12-15T10:00:00Z");
    private static final ItemId ITEM = ItemId.of(100);
    private static final LenderId OWNER = LenderId.of(1);
    private static final BorrowerRefId REF = BorrowerRefId.of(200);

    private final ManualLoanReader reader = mock(ManualLoanReader.class);
    private final ManualLoanWriter writer = mock(ManualLoanWriter.class);
    private final BorrowerReferenceReader borrowers = mock(BorrowerReferenceReader.class);
    private final PermissionChecker permissions = mock(PermissionChecker.class);
    private final IClock clock = mock(IClock.class);
    private final TransactionalOperator tx = mock(TransactionalOperator.class);
    private final ReactiveTransaction status = mock(ReactiveTransaction.class);
    private final ManualLoanItem item = new ManualLoanItem(ITEM, OWNER, ItemNameSnapshot.of("相機"), true);
    private final BorrowerReference borrower = new BorrowerReference(REF, BorrowerNameSnapshot.of("王小明"));
    private static final String OPERATION = "order.manual.create";
    private final IdempotencyUseCase idempotency = mock(IdempotencyUseCase.class);
    private Throwable transactionError;
    private final CreateManualLoanService service =
            new CreateManualLoanService(reader, writer, borrowers, permissions, clock, tx, idempotency);

    @BeforeEach
    void setUp() {
        when(permissions.require(PERMISSION)).thenReturn(Mono.just(
                new CurrentUserContext(1L, "public-user-id", "owner", "owner@example.com", "active")));
        when(tx.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return Flux.defer(() -> Flux.from(callback.doInTransaction(status)))
                    .doOnError(error -> transactionError = error);
        });
        when(idempotency.execute(eq(OWNER.value()), eq(OPERATION), eq(KEY),
                any(CreateManualLoanPayload.class), eq(CreateManualLoanReceipt.class), any()))
                .thenAnswer(invocation -> {
            Supplier<Mono<CreateManualLoanReceipt>> action = invocation.getArgument(5);
            return Mono.defer(action);
        });
        when(clock.now()).thenReturn(NOW);
        when(reader.lockOwnedItem(ITEM, OWNER)).thenReturn(Mono.just(item));
        conflict(ManualLoanConflict.NONE);
        when(borrowers.findByLenderAndId(OWNER, REF)).thenReturn(Mono.just(borrower));
        when(writer.insert(any(ManualLoan.class))).thenReturn(Mono.just(900L));
    }

    private void conflict(ManualLoanConflict value) {
        when(reader.findConflict(eq(ITEM), any(BorrowedAt.class), nullable(ReturnedAt.class))).thenReturn(Mono.just(value));
    }

    private Result<CreateManualLoanResult> execute() {
        return run(START, "含電池及充電器");
    }

    private Result<CreateManualLoanResult> run(Instant start, String note) {
        return service.execute(new CreateManualLoanCommand(KEY, ITEM, REF, start, null, note)).block();
    }

    private CreateManualLoanResult success(Result<CreateManualLoanResult> result) {
        assertTrue(result.isSuccess());
        return result.match(value -> value, code -> { throw new AssertionError(code); });
    }

    private void failure(Result<CreateManualLoanResult> result, String expected) {
        assertTrue(result.isFailure());
        String actual = result.match(value -> "unexpected-success", code -> code);
        assertEquals(expected, actual);
    }

    private ManualLoan captured() {
        var captor = ArgumentCaptor.forClass(ManualLoan.class);
        verify(writer).insert(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsManualLoan() {
        var r = success(execute());
        assertEquals(900L, r.orderId());
        assertEquals(ITEM, r.itemId());
        assertEquals(REF, r.borrowerRefId());
        assertEquals(LoanSource.MANUAL, r.source());
        assertEquals(LoanStatus.BORROWED, r.status());
        assertEquals(START, r.borrowedAt());
        assertEquals(NOW, r.createdAt());
    }

    @Test
    void persistsAuthenticatedLender() {
        execute();
        assertEquals(OWNER, captured().lenderId());
    }

    @Test
    void usesBorrowerReferenceFromReader() {
        execute();
        assertEquals(borrower, captured().borrower());
        verify(borrowers).findByLenderAndId(OWNER, REF);
    }

    @Test
    void capturesBorrowerName() {
        assertEquals("王小明", success(execute()).borrowerNameSnapshot().value());
        assertEquals("王小明", captured().borrower().nameSnapshot().value());
    }

    @Test
    void capturesItemName() {
        assertEquals("相機", success(execute()).itemNameSnapshot().value());
        assertEquals(item.nameSnapshot(), captured().itemNameSnapshot());
    }

    @Test
    void persistsManualNote() {
        execute();
        assertEquals("含電池及充電器", captured().note().value());
    }

    @Test
    void defaultsBorrowedAtToCurrentTime() {
        assertEquals(NOW, success(run(null, null)).borrowedAt());
        assertEquals(NOW, captured().borrowedAt().value());
    }

    @Test
    void normalizesMissingNote() {
        success(run(START, null));
        assertTrue(captured().note().isEmpty());
    }

    @Test
    void supportsBackdatedLoan() {
        var result = success(execute());
        assertTrue(result.borrowedAt().isBefore(result.createdAt()));
    }

    @Test
    void trimsManualNote() {
        success(run(START, "  測試備註  "));
        assertEquals("測試備註", captured().note().value());
    }

    @Test
    void requiresManualLoanPermission() {
        execute();
        verify(permissions).require(PERMISSION);
    }

    @Test
    void permissionFailureStopsProcessing() {
        var denied = new IllegalStateException("Permission denied");
        when(permissions.require(PERMISSION)).thenReturn(Mono.error(denied));
        assertSame(denied, assertThrows(IllegalStateException.class, this::execute));
        verifyNoInteractions(reader, borrowers, writer, tx);
    }

    @Test
    void rejectsMissingItem() {
        when(reader.lockOwnedItem(ITEM, OWNER)).thenReturn(Mono.empty());
        failure(execute(), ITEM_NOT_FOUND);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void rejectsItemOwnedByAnotherLender() {
        when(reader.lockOwnedItem(ITEM, OWNER)).thenReturn(Mono.just(
                new ManualLoanItem(ITEM, LenderId.of(999), item.nameSnapshot(), true)));
        failure(execute(), ITEM_NOT_FOUND);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void rejectsUnavailableItem() {
        when(reader.lockOwnedItem(ITEM, OWNER)).thenReturn(Mono.just(
                new ManualLoanItem(ITEM, OWNER, item.nameSnapshot(), false)));
        failure(execute(), ITEM_UNAVAILABLE);
        verify(reader, never()).findConflict(any(), any(), any());
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void rejectsMissingBorrower() {
        when(borrowers.findByLenderAndId(OWNER, REF)).thenReturn(Mono.empty());
        failure(execute(), BORROWER_NOT_FOUND);
        verifyNoInteractions(writer);
    }

    @Test
    void rejectsActiveLoan() {
        conflict(ManualLoanConflict.ACTIVE_LOAN);
        failure(execute(), ACTIVE_LOAN_EXISTS);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void rejectsHistoryOverlap() {
        conflict(ManualLoanConflict.HISTORY_OVERLAP);
        failure(execute(), HISTORY_OVERLAP);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void checksConflictUsingActualBorrowingTime() {
        execute();
        verify(reader).findConflict(ITEM, BorrowedAt.of(START, NOW), null);
    }

    @Test
    void rejectsFutureBorrowingTime() {
        failure(run(NOW.plusSeconds(1), null), BORROWED_AT_IN_FUTURE);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void rejectsOversizedNote() {
        failure(run(START, "a".repeat(2001)), NOTE_TOO_LONG);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void acceptsMaximumLengthNote() {
        success(run(START, "a".repeat(2000)));
        assertEquals(2000, captured().note().value().length());
    }

    @Test
    void executesInsideTransaction() {
        execute();
        verify(tx).execute(any());
    }

    @Test
    void successfulLoanDoesNotMarkRollback() {
        success(execute());
        verify(status, never()).setRollbackOnly();
    }

    @Test
    void missingBorrowerEmitsTransactionalError() {
        when(borrowers.findByLenderAndId(OWNER, REF)).thenReturn(Mono.empty());
        execute();
        assertEquals(BORROWER_NOT_FOUND, assertInstanceOf(ManualLoanRejectedException.class, transactionError).error().code());
    }

    @Test
    void activeLoanEmitsTransactionalError() {
        conflict(ManualLoanConflict.ACTIVE_LOAN);
        execute();
        assertEquals(ACTIVE_LOAN_EXISTS, assertInstanceOf(ManualLoanRejectedException.class, transactionError).error().code());
    }

    @Test
    void readsClockOnlyOnce() {
        execute();
        verify(clock).now();
    }

    @Test
    void locksItemBeforeCheckingConflictAndWriting() {
        success(execute());
        var order = inOrder(reader, clock, borrowers, writer);
        order.verify(reader).lockOwnedItem(ITEM, OWNER);
        order.verify(clock).now();
        order.verify(reader).findConflict(eq(ITEM), any(BorrowedAt.class), nullable(ReturnedAt.class));
        order.verify(borrowers).findByLenderAndId(OWNER, REF);
        order.verify(writer).insert(any(ManualLoan.class));
    }

    @Test
    void propagatesUnexpectedDatabaseError() {
        var error = new DataIntegrityViolationException("Unexpected constraint");
        when(writer.insert(any())).thenReturn(Mono.error(error));
        assertSame(error, assertThrows(DataIntegrityViolationException.class, this::execute));
    }

    @Test
    void propagatesBorrowerLookupFailure() {
        var error = new IllegalStateException("Borrower lookup failed");
        when(borrowers.findByLenderAndId(OWNER, REF)).thenReturn(Mono.error(error));
        assertSame(error, assertThrows(IllegalStateException.class, this::execute));
        verifyNoInteractions(writer);
    }

    @Test
    void rejectsEmptyInsertResult() {
        when(writer.insert(any())).thenReturn(Mono.empty());
        assertThrows(IllegalStateException.class, this::execute);
    }

    @Test
    void rejectsEmptyConflictResult() {
        when(reader.findConflict(eq(ITEM), any(), nullable(ReturnedAt.class))).thenReturn(Mono.empty());
        assertThrows(IllegalStateException.class, this::execute);
        verifyNoInteractions(borrowers, writer);
    }

    @Test
    void usesActorOperationAndPayload() {
        success(execute());
        verify(idempotency).execute(eq(OWNER.value()), eq(OPERATION), eq(KEY),
                eq(new CreateManualLoanPayload(100, 200, START, "含電池及充電器", null)),
                eq(CreateManualLoanReceipt.class), any());
    }

    private void stubReplay(Mono<CreateManualLoanReceipt> response) {
        doReturn(response).when(idempotency).execute(eq(OWNER.value()), eq(OPERATION), eq(KEY),
                any(CreateManualLoanPayload.class), eq(CreateManualLoanReceipt.class), any());
    }

    @Test
    void replayRequiresPermissionAndSkipsWrites() {
        var receipt = new CreateManualLoanReceipt(900, 100, 200, "王小明", "相機",
                "manual", "borrowed", START, null, NOW);
        stubReplay(Mono.just(receipt));
        assertEquals(receipt.toResult(), success(execute()));
        verify(permissions).require(PERMISSION);
        verifyNoInteractions(reader, borrowers, writer, clock);
    }

    @Test
    void conflictStopsCreation() {
        stubReplay(Mono.error(new IdempotencyConflictException()));
        assertThrows(IdempotencyConflictException.class, this::execute);
        verifyNoInteractions(reader, borrowers, writer);
    }

    @Test
    void inProgressStopsCreation() {
        stubReplay(Mono.error(new IdempotencyInProgressException()));
        assertThrows(IdempotencyInProgressException.class, this::execute);
        verifyNoInteractions(reader, borrowers, writer);
    }

    @Test
    void deniedPermissionDoesNotAcquireKey() {
        when(permissions.require(PERMISSION)).thenReturn(Mono.error(new AccessDeniedException("Denied")));
        assertThrows(AccessDeniedException.class, this::execute);
        verifyNoInteractions(idempotency, reader, borrowers, writer);
    }

    @Test
    void rejectsInvalidReturnsBeforeWriting() {
        failure(service.execute(new CreateManualLoanCommand(KEY, ITEM, REF, null, NOW, null)).block(),
                BORROWED_AT_REQUIRED);
        failure(service.execute(new CreateManualLoanCommand(KEY, ITEM, REF, START, NOW.plusSeconds(1), null)).block(),
                RETURNED_AT_IN_FUTURE);
        failure(service.execute(new CreateManualLoanCommand(KEY, ITEM, REF, START, START.minusSeconds(1), null)).block(),
                RETURNED_AT_BEFORE_BORROWED_AT);
        verifyNoInteractions(writer);
    }

    @Test
    void recordsPastLoanEvenWhenItemIsCurrentlyUnavailable() {
        when(reader.lockOwnedItem(ITEM, OWNER)).thenReturn(Mono.just(
                new ManualLoanItem(ITEM, OWNER, item.nameSnapshot(), false)));
        var end = NOW.minusSeconds(60);
        var result = success(service.execute(new CreateManualLoanCommand(KEY, ITEM, REF, START, end, null)).block());
        assertEquals(LoanStatus.RETURNED, result.status());
        assertEquals(end, result.returnedAt());
        assertEquals(NOW, result.createdAt());
        verify(reader).findConflict(ITEM, BorrowedAt.of(START, NOW), ReturnedAt.of(end, START, NOW));
    }
}
