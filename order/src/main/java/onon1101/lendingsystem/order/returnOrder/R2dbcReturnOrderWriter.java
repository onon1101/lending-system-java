package onon1101.lendingsystem.order.returnOrder;

import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.r2dbc.core.DatabaseClient;
import onon1101.lendingsystem.order.port.LoanItemStateWriter;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcReturnOrderWriter implements ReturnOrderWriter {

    private final DatabaseClient databaseClient;
    private final LoanItemStateWriter itemStates;

    public R2dbcReturnOrderWriter(DatabaseClient databaseClient, LoanItemStateWriter itemStates) {
        this.itemStates = itemStates;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> returnOrder(long orderId, long lenderId, long itemId, Instant returnedAt) {
        return databaseClient
                .sql(
                        """
                        UPDATE app_order.loan_records
                        SET status = 'returned',
                            returned_at = :returnedAt,
                            closed_at = :returnedAt,
                            updated_at = :returnedAt,
                            version = version + 1
                        WHERE id = :orderId
                          AND lender_id = :lenderId
                          AND item_id = :itemId
                          AND status IN ('borrowed')
                        """)
                .bind("orderId", orderId)
                .bind("lenderId", lenderId)
                .bind("itemId", itemId)
                .bind("returnedAt", returnedAt.atOffset(ZoneOffset.UTC))
                .fetch()
                .rowsUpdated()
                .map(
                        rows -> {
                            if (rows == 1L) {
                                return true;
                            }

                            if (rows == 0L) {
                                return false;
                            }

                            throw new IllegalStateException(
                                    "Expected to returnOrder at most one order, affected "
                                            + rows
                                            + " rows.");
                        })
                .flatMap(updated -> !updated ? Mono.just(false)
                        : itemStates.restoreAfterReturn(itemId, lenderId, returnedAt).thenReturn(true));
    }
}
