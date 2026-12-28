package onon1101.lendingsystem.order.manual.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.order.domain.*;
import onon1101.lendingsystem.order.manual.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreateManualLoanWebMapperTest {
    private static final String KEY = "manual-loan-test-key";
    private static final Instant START = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-21T08:00:00Z");
    private final ExternalIdCodec ids = mock(ExternalIdCodec.class);
    private final CreateManualLoanWebMapper mapper = new CreateManualLoanWebMapper(ids);
    private final CreateManualLoanRequest request =
            new CreateManualLoanRequest("item-token", "borrower-token", START, null, "含電池及充電器");
    private final CreateManualLoanResult result = new CreateManualLoanResult(
            900L, ItemId.of(100), BorrowerRefId.of(200), BorrowerNameSnapshot.of("王小明"),
            ItemNameSnapshot.of("相機"), LoanSource.MANUAL, LoanStatus.BORROWED, START, null, NOW);

    @BeforeEach
    void setUp() {
        when(ids.decode(Resource.ITEM, "item-token")).thenReturn(100L);
        when(ids.decode(Resource.BORROWER, "borrower-token")).thenReturn(200L);
        when(ids.encode(Resource.LOAN, 900L)).thenReturn("order-token");
        when(ids.encode(Resource.ITEM, 100L)).thenReturn("item-token");
        when(ids.encode(Resource.BORROWER, 200L)).thenReturn("borrower-token");
    }

    @Test
    void mapsRequestToCommand() {
        assertEquals(new CreateManualLoanCommand(KEY, ItemId.of(100), BorrowerRefId.of(200), START, null,
                "含電池及充電器"), mapper.toCommand(KEY, request));
    }

    @Test
    void decodesItem() {
        mapper.toCommand(KEY, request);
        verify(ids).decode(Resource.ITEM, "item-token");
    }

    @Test
    void decodesBorrower() {
        mapper.toCommand(KEY, request);
        verify(ids).decode(Resource.BORROWER, "borrower-token");
        verify(ids, never()).decode(eq(Resource.USER), anyString());
    }

    @Test
    void preservesOptionalFields() {
        var command = mapper.toCommand(KEY, new CreateManualLoanRequest("item-token", "borrower-token", null, null, null));
        assertNull(command.borrowedAt());
        assertNull(command.note());
    }

    @Test
    void leavesNormalizationToDomain() {
        var input = new CreateManualLoanRequest("item-token", "borrower-token", null, null, "  測試  ");
        assertEquals("  測試  ", mapper.toCommand(KEY, input).note());
    }

    @Test
    void rejectsInvalidItem() {
        when(ids.decode(Resource.ITEM, "item-token"))
                .thenThrow(new InvalidExternalIdException());
        assertThrows(InvalidExternalIdException.class, () -> mapper.toCommand(KEY, request));
        verify(ids, never()).decode(eq(Resource.BORROWER), anyString());
    }

    @Test
    void rejectsInvalidBorrower() {
        when(ids.decode(Resource.BORROWER, "borrower-token"))
                .thenThrow(new InvalidExternalIdException());
        assertThrows(InvalidExternalIdException.class, () -> mapper.toCommand(KEY, request));
    }

    @Test
    void mapsResponse() {
        assertEquals(new CreateManualLoanResponse("order-token", "item-token", "borrower-token",
                "王小明", "相機", "manual", "borrowed", START, null, NOW), mapper.toResponse(result));
    }

    @Test
    void encodesLoan() {
        mapper.toResponse(result);
        verify(ids).encode(Resource.LOAN, 900L);
    }

    @Test
    void encodesBorrower() {
        mapper.toResponse(result);
        verify(ids).encode(Resource.BORROWER, 200L);
        verify(ids, never()).encode(eq(Resource.USER), anyLong());
    }

    @Test
    void rejectsNullRequest() {
        assertThrows(NullPointerException.class, () -> mapper.toCommand(KEY, null));
    }

    @Test
    void rejectsNullResult() {
        assertThrows(NullPointerException.class, () -> mapper.toResponse(null));
    }

    @Test
    void rejectsNullCodec() {
        assertThrows(NullPointerException.class, () -> new CreateManualLoanWebMapper(null));
    }

    @Test
    void preservesIdempotencyKey() {
        assertEquals(KEY, mapper.toCommand(KEY, request).idempotencyKey());
    }

    @Test
    void rejectsInvalidKey() {
        assertThrows(IllegalArgumentException.class, () -> mapper.toCommand("invalid key", request));
    }
}
