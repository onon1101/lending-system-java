package onon1101.lendingsystem.borrower.create;

import onon1101.lendingsystem.shared.domain.UserId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import java.util.function.Supplier;
import onon1101.lendingsystem.application.idempotency.IdempotencyService;
import onon1101.lendingsystem.borrower.error.*;

import onon1101.lendingsystem.borrower.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

class CreateBorrowerServiceTest {
    private final PermissionChecker permissions = mock(PermissionChecker.class);
    private final CreateBorrowerWriter store = mock(CreateBorrowerWriter.class);
    private final UserId owner = UserId.of(1);
    private final Instant now = Instant.parse("2026-01-02T00:00:00Z");
    private final IdempotencyService keys = mock(IdempotencyService.class);

    private final CreateBorrowerService service = new CreateBorrowerService(
            store, permissions, keys, () -> now);

    @BeforeEach
    void setUp() {
        var user = new CurrentUserContext(1L, "public", "chen", "chen@example.com", "active");
        when(permissions.require("borrower:create")).thenReturn(Mono.just(user));
        when(keys.execute(eq(1L), eq("borrower.create"), eq("key"), any(),
                eq(CreateBorrowerResult.class), any())).thenAnswer(invocation -> {
            Supplier<Mono<CreateBorrowerResult>> action = invocation.getArgument(5);
            return action.get();
        });
        when(store.create(eq(owner), any(), eq(now))).thenReturn(Mono.just("token"));
    }

    private CreateBorrowerResult run(String name) {
        return service.create(new CreateBorrowerCommand("key", name)).block();
    }

    @Test
    void denyAccess() {
        when(permissions.require("borrower:create")).thenReturn(Mono.error(new AccessDeniedException("Denied")));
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
        var previous = new CreateBorrowerResult("token");
        doReturn(Mono.just(previous)).when(keys).execute(eq(1L), eq("borrower.create"), eq("key"), any(), eq(CreateBorrowerResult.class), any());
        assertEquals(previous, run("David"));
        verifyNoInteractions(store);
    }

    @Test
    void createBorrower() {
        assertEquals("token", run("David").borrowerId());
    }

    @Test
    void normalizeName() {
        run("  David ");
        verify(store).create(owner, BorrowerDisplayName.of("David"), now);
    }

    @Test
    void rejectLongName() {
        assertThrows(InvalidBorrowerNameException.class, () -> run("a".repeat(101)));
        verifyNoInteractions(store);
    }
}
