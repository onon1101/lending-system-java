package onon1101.lendingsystem.borrower.update;

import onon1101.lendingsystem.shared.domain.UserId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import java.util.function.Supplier;
import onon1101.lendingsystem.application.idempotency.IdempotencyService;
import onon1101.lendingsystem.borrower.error.*;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.borrower.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

class UpdateBorrowerServiceTest {
    private final PermissionChecker permissions = mock(PermissionChecker.class);
    private final UpdateBorrowerRepository store = mock(UpdateBorrowerRepository.class);
    private final UserId owner = UserId.of(1);
    private final Instant now = Instant.parse("2026-01-02T00:00:00Z");
    private final IdempotencyService keys = mock(IdempotencyService.class);
    private final ExternalIdCodec codec = mock(ExternalIdCodec.class);
    private final BorrowerId id = BorrowerId.of(101);
    private final Borrower borrower = Borrower.create(
            id, owner, BorrowerDisplayName.of("小明"), now.minusSeconds(10));
    private final UpdateBorrowerService service = new UpdateBorrowerService(
            store, permissions, keys, codec, () -> now);

    @BeforeEach
    void setUp() {
        var user = new CurrentUserContext(1L, "public", "chen", "chen@example.com", "active");
        when(permissions.require("borrower:update:own")).thenReturn(Mono.just(user));
        when(keys.execute(eq(1L), eq("borrower.update"), eq("key"), any(),
                eq(UpdateBorrowerResult.class), any())).thenAnswer(invocation -> {
            Supplier<Mono<UpdateBorrowerResult>> action = invocation.getArgument(5);
            return action.get();
        });
        when(codec.decode(ExternalIdCodec.Resource.BORROWER, "token")).thenReturn(101L);
        when(store.findForUpdate(id, owner)).thenReturn(Mono.just(borrower));
        when(store.updateDisplayName(borrower)).thenReturn(Mono.empty());
    }

    private UpdateBorrowerResult run(String name) {
        return service.update(new UpdateBorrowerCommand("key", "token", name)).block();
    }

    @Test
    void denyAccess() {
        when(permissions.require("borrower:update:own")).thenReturn(Mono.error(new AccessDeniedException("Denied")));
        assertThrows(AccessDeniedException.class, () -> run("David"));
        verifyNoInteractions(store);
    }

    @Test
    void rejectBlank() {
        assertThrows(InvalidBorrowerNameException.class, () -> run("   "));
        verifyNoInteractions(store);
    }

    @Test
    void replay() {
        var previous = new UpdateBorrowerResult("token", "David");
        doReturn(Mono.just(previous)).when(keys).execute(eq(1L), eq("borrower.update"), eq("key"), any(), eq(UpdateBorrowerResult.class), any());
        assertEquals(previous, run("David"));
        verifyNoInteractions(store);
    }

    @Test
    void rename() {
        assertEquals("David", run("David").displayName());
        assertEquals(now, borrower.updatedAt());
        verify(store).updateDisplayName(borrower);
    }

    @Test
    void keepLink() {
        borrower.linkTo(UserId.of(2), now.minusSeconds(1));
        run("David");
        assertTrue(borrower.isLinkedTo(UserId.of(2)));
    }

    @Test
    void unchanged() {
        run("小明");
        verify(store, never()).updateDisplayName(any());
    }

    @Test
    void normalized() {
        run(" 小明 ");
        verify(store, never()).updateDisplayName(any());
    }

    @Test
    void notOwned() {
        when(store.findForUpdate(id, owner)).thenReturn(Mono.empty());
        assertThrows(BorrowerNotFoundException.class, () -> run("David"));
        verify(store, never()).updateDisplayName(any());
    }

    @Test
    void invalidId() {
        when(codec.decode(ExternalIdCodec.Resource.BORROWER, "token")).thenThrow(new InvalidExternalIdException());
        assertThrows(InvalidExternalIdException.class, () -> run("David"));
        verifyNoInteractions(store);
    }
}
