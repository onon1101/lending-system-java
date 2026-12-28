package onon1101.lendingsystem.integration.order.borrower;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;
import onon1101.lendingsystem.borrower.domain.BorrowerId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerQuery;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerResult;
import onon1101.lendingsystem.borrower.lookup.LookupBorrowerUseCase;
import onon1101.lendingsystem.order.domain.BorrowerNameSnapshot;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class BorrowerReferenceReaderAdapterTest {
    private final LookupBorrowerUseCase lookup = mock(LookupBorrowerUseCase.class);
    private final BorrowerReferenceReaderAdapter adapter = new BorrowerReferenceReaderAdapter(lookup);
    private final LenderId lender = LenderId.of(1);
    private final BorrowerRefId id = BorrowerRefId.of(101);
    private final LookupBorrowerQuery query = new LookupBorrowerQuery(OwnerId.of(1), BorrowerId.of(101));

    @Test
    void returnsReference() {
        var result = new LookupBorrowerResult(query.borrowerId(), BorrowerDisplayName.of("小明"));
        when(lookup.execute(query)).thenReturn(Mono.just(result));
        assertEquals(new BorrowerReference(id, BorrowerNameSnapshot.of("小明")),
                adapter.findByLenderAndId(lender, id).block());
    }

    @Test
    void missingBorrowerReturnsEmpty() {
        when(lookup.execute(query)).thenReturn(Mono.empty());
        assertTrue(adapter.findByLenderAndId(lender, id).blockOptional().isEmpty());
    }

    @Test
    void forwardsBothIdsExactlyOnce() {
        when(lookup.execute(query)).thenReturn(Mono.empty());
        adapter.findByLenderAndId(lender, id).block();
        verify(lookup).execute(query);
        verifyNoMoreInteractions(lookup);
    }

    @Test
    void propagatesLookupError() {
        var failure = new IllegalStateException("Database unavailable");
        when(lookup.execute(query)).thenReturn(Mono.error(failure));
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> adapter.findByLenderAndId(lender, id).block()));
    }

    @Test
    void rejectsNullLookup() {
        assertThrows(NullPointerException.class, () -> new BorrowerReferenceReaderAdapter(null));
    }
}
