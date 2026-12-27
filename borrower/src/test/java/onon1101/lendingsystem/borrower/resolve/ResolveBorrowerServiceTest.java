package onon1101.lendingsystem.borrower.resolve;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.borrower.domain.*;
import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class ResolveBorrowerServiceTest {
    private final ResolveBorrowerRepository repo = mock(ResolveBorrowerRepository.class);
    private final BorrowerAccountReader accounts = mock(BorrowerAccountReader.class);
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");
    private final ResolveBorrowerService service = new ResolveBorrowerService(repo, accounts, () -> now);
    private final OwnerId owner = OwnerId.of(1);
    private final LinkedUserId user = LinkedUserId.of(2);
    private final ResolveBorrowerCommand command = new ResolveBorrowerCommand(owner, user);
    private final BorrowerDisplayName name = BorrowerDisplayName.of("david");
    private final ResolveBorrowerResult existing =
            new ResolveBorrowerResult(BorrowerId.of(101), BorrowerDisplayName.of("大衛"));

    @Test
    void existingAliasSkipsAccountLookupAndInsert() {
        when(repo.findLinkedBorrower(owner, user)).thenReturn(Mono.just(existing));
        assertEquals(existing, service.execute(command).block());
        verifyNoInteractions(accounts);
        verify(repo, never()).createIfAbsent(any(), any(), any(), any());
    }

    private void missingThen(Mono<ResolveBorrowerResult> reread) {
        when(repo.findLinkedBorrower(owner, user)).thenReturn(Mono.empty()).thenReturn(reread);
        when(accounts.findDefaultDisplayName(user)).thenReturn(Mono.just(name));
        when(repo.createIfAbsent(owner, user, name, now)).thenReturn(Mono.empty());
    }

    @Test
    void createsUsingDefaultName() {
        var created = new ResolveBorrowerResult(BorrowerId.of(102), name);
        missingThen(Mono.just(created));
        assertEquals(created, service.execute(command).block());
        verify(repo).createIfAbsent(owner, user, name, now);
    }

    @Test
    void usesWinnerOfConcurrentInsert() {
        missingThen(Mono.just(existing));
        assertEquals(existing, service.execute(command).block());
    }

    @Test
    void missingAfterInsertIsAnError() {
        missingThen(Mono.empty());
        assertThrows(IllegalStateException.class, () -> service.execute(command).block());
    }

    @Test
    void missingUserDoesNotInsert() {
        when(repo.findLinkedBorrower(owner, user)).thenReturn(Mono.empty());
        when(accounts.findDefaultDisplayName(user)).thenReturn(Mono.empty());
        assertThrows(IllegalStateException.class, () -> service.execute(command).block());
        verify(repo, never()).createIfAbsent(any(), any(), any(), any());
    }

    @Test
    void rejectsSelfLink() {
        var invalid = new ResolveBorrowerCommand(owner, LinkedUserId.of(owner.value()));
        assertThrows(BorrowerDomainException.class, () -> service.execute(invalid).block());
        verifyNoInteractions(repo, accounts);
    }

    @Test
    void propagatesStorageErrors() {
        var error = new IllegalStateException("unavailable");
        when(repo.findLinkedBorrower(owner, user)).thenReturn(Mono.error(error));
        assertSame(error, assertThrows(IllegalStateException.class, () -> service.execute(command).block()));
    }
}
