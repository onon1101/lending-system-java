package onon1101.lendingsystem.order.borrow;

import java.time.ZoneOffset;

import org.springframework.r2dbc.core.DatabaseClient;
import onon1101.lendingsystem.order.port.LoanItemStateWriter;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

@Repository
public class R2dbcBorrowOrderWriter
        implements BorrowOrderWriter {

    private static final String BORROW_ORDER = """
            UPDATE app_order.loan_records
            SET
                status = 'borrowed',
                borrower_ref_id = :borrowerRefId,
                borrower_name_snapshot = :borrowerNameSnapshot,
                borrowed_at = :borrowedAt,
                updated_at = :borrowedAt,
                version = version + 1
            WHERE id = :orderId
                AND lender_id = :lenderId
                AND item_id = :itemId
                AND borrower_id = :borrowerUserId
                AND source = 'request'
                AND status = 'approved'
            """;

    private final DatabaseClient databaseClient;
    private final LoanItemStateWriter itemStates;

    public R2dbcBorrowOrderWriter(
            DatabaseClient databaseClient,
            LoanItemStateWriter itemStates
    ) {
        this.itemStates = itemStates;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> borrow(
            BorrowTransition transition
    ) {
        return databaseClient
                .sql(BORROW_ORDER)
                .bind(
                        "orderId",
                        transition.orderId()
                )
                .bind(
                        "lenderId",
                        transition.lenderId().value()
                )
                .bind(
                        "itemId",
                        transition.itemId()
                )
                .bind(
                        "borrowerUserId",
                        transition.borrowerUserId().value()
                )
                .bind(
                        "borrowerRefId",
                        transition.borrowerRefId().value()
                )
                .bind(
                        "borrowerNameSnapshot",
                        transition.borrowerNameSnapshot().value()
                )
                .bind(
                        "borrowedAt",
                        transition.borrowedAt()
                                .atOffset(ZoneOffset.UTC)
                )
                .fetch()
                .rowsUpdated()
                .map(rows -> {
                    if (rows == 1L) {
                        return true;
                    }

                    if (rows == 0L) {
                        return false;
                    }

                    throw new IllegalStateException(
                            "Unexpected borrow update count: " + rows
                    );
                })
                .flatMap(updated -> !updated ? Mono.just(false)
                        : itemStates.markBorrowed(transition.itemId(), transition.lenderId().value(),
                                transition.borrowedAt()).thenReturn(true));
    }
}
