package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import reactor.core.publisher.Flux;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

class ListBorrowersServiceTest {
    private final PermissionChecker permissions = mock(PermissionChecker.class);
    private final ListBorrowersReader store = mock(ListBorrowersReader.class);
    private final OwnerId owner = OwnerId.of(1);
    private final Instant now = Instant.parse("2026-01-02T00:00:00Z");
    private final ListBorrowersQuery query = new ListBorrowersQuery(new PageSpec(0, 2));
    private final ListedBorrower a = new ListedBorrower("a", "小明", false, now, now);
    private final ListedBorrower b = new ListedBorrower("b", "小明", true, now, now);
    private final ListBorrowersService service = new ListBorrowersService(
            store, permissions);

    @BeforeEach
    void setUp() {
        var user = new CurrentUserContext(1L, "public", "chen", "chen@example.com", "active");
        when(permissions.require("borrower:read:own")).thenReturn(Mono.just(user));
    }

    @Test
    void denyAccess() {
        when(permissions.require("borrower:read:own")).thenReturn(Mono.error(new AccessDeniedException("Denied")));
        assertThrows(AccessDeniedException.class, () -> service.list(query).block());
        verifyNoInteractions(store);
    }

    @Test
    void emptyList() {
        when(store.findByOwner(owner, query)).thenReturn(Flux.empty());
        var result = service.list(query).block();
        assertTrue(result.borrowers().isEmpty());
    }

    @Test
    void ownList() {
        when(store.findByOwner(owner, query)).thenReturn(Flux.just(a, b));
        var result = service.list(query).block();
        assertEquals(2, result.borrowers().size());
        assertFalse(result.hasNext());
    }

    @Test
    void nextPage() {
        when(store.findByOwner(owner, query)).thenReturn(Flux.just(a, b, a));
        var result = service.list(query).block();
        assertTrue(result.hasNext());
        assertEquals(2, result.borrowers().size());
    }

    @Test
    void sameName() {
        when(store.findByOwner(owner, query)).thenReturn(Flux.just(a, b));
        var result = service.list(query).block();
        assertNotEquals(result.borrowers().getFirst().borrowerId(), result.borrowers().getLast().borrowerId());
    }

    @Test
    void linkedStatus() {
        when(store.findByOwner(owner, query)).thenReturn(Flux.just(a, b));
        var result = service.list(query).block();
        assertFalse(result.borrowers().getFirst().linked());
        assertTrue(result.borrowers().getLast().linked());
    }
}
