package onon1101.lendingsystem.borrower.lookup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class LookupBorrowerServiceTest {
    private final LookupBorrowerReader reader = mock(LookupBorrowerReader.class);
    private final LookupBorrowerService service = new LookupBorrowerService(reader);
    private final OwnerId owner = OwnerId.of(1);
    private final BorrowerId id = BorrowerId.of(101);
    private final LookupBorrowerQuery query = new LookupBorrowerQuery(owner, id);

    @Test
    void returnsExistingBorrower() {
        var expected = new LookupBorrowerResult(id, BorrowerDisplayName.of("小明"));
        when(reader.findByOwnerAndId(owner, id)).thenReturn(Mono.just(expected));
        assertEquals(expected, service.execute(query).block());
        verify(reader).findByOwnerAndId(owner, id);
    }

    @Test
    void preservesCustomName() {
        var expected = new LookupBorrowerResult(id, BorrowerDisplayName.of("公司同事大衛"));
        when(reader.findByOwnerAndId(owner, id)).thenReturn(Mono.just(expected));
        assertEquals("公司同事大衛", service.execute(query).block().displayName().value());
    }

    @Test
    void missingBorrowerReturnsEmpty() {
        when(reader.findByOwnerAndId(owner, id)).thenReturn(Mono.empty());
        assertTrue(service.execute(query).blockOptional().isEmpty());
    }

    @Test
    void passesSpecifiedOwner() {
        var other = OwnerId.of(2);
        when(reader.findByOwnerAndId(other, id)).thenReturn(Mono.empty());
        service.execute(new LookupBorrowerQuery(other, id)).block();
        verify(reader).findByOwnerAndId(other, id);
        verifyNoMoreInteractions(reader);
    }

    @Test
    void rejectsNullQuery() {
        assertThrows(NullPointerException.class, () -> service.execute(null));
        verifyNoInteractions(reader);
    }

    @Test
    void rejectsNullOwner() {
        assertThrows(NullPointerException.class, () -> new LookupBorrowerQuery(null, id));
    }

    @Test
    void rejectsNullBorrowerId() {
        assertThrows(NullPointerException.class, () -> new LookupBorrowerQuery(owner, null));
    }

    @Test
    void propagatesStorageError() {
        var failure = new IllegalStateException("Database unavailable");
        when(reader.findByOwnerAndId(owner, id)).thenReturn(Mono.error(failure));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.execute(query).block()));
    }
}
