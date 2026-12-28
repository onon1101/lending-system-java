package onon1101.lendingsystem.order.list;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import onon1101.lendingsystem.web.pagination.PaginationResponse;
import org.junit.jupiter.api.Test;

class ListOrderResponseTest {
    private final ListedOrder manual = new ListedOrder("lender", "order", "item", "相機", null, "ref",
            null, "王小明", "owner", "owner-name", "manual", "borrowed",
            null, null, null, Instant.EPOCH, null, Instant.EPOCH.plusSeconds(10));

    @Test
    void manualFields() {
        var response = ListOrderResponse.OrderResponse.from(manual);
        assertEquals("lender", response.direction());
        assertEquals("manual", response.source());
        assertEquals("borrowed", response.status());
        assertEquals("王小明", response.borrowerDisplayName());
        assertEquals("ref", response.borrowerRefId());
        assertNull(response.borrowerId());
        assertNull(response.borrowerUsername());
        assertNull(response.requestedAt());
        assertEquals(manual.borrowedAt(), response.borrowedAt());
        assertEquals(manual.createdAt(), response.createdAt());
    }

    @Test
    void pagination() {
        var response = ListOrderResponse.from(new ListOrderResult(List.of(manual), 2, 10, true));
        assertEquals(1, response.orders().size());
        assertEquals(new PaginationResponse(2, 10, true), response.pagination());
    }

    @Test
    void emptyList() {
        assertTrue(ListOrderResponse.from(new ListOrderResult(List.of(), 0, 10, false)).orders().isEmpty());
    }
}
