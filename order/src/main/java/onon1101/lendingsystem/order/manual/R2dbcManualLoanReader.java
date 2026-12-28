package onon1101.lendingsystem.order.manual;

import onon1101.lendingsystem.order.domain.BorrowedAt;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.ItemNameSnapshot;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.domain.ManualLoan;
import onon1101.lendingsystem.order.manual.port.ManualLoanReader;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.ZoneOffset;
import java.util.Objects;

@Repository
public class R2dbcManualLoanReader implements ManualLoanReader {

    private static final String LOCK_OWNED_ITEM = """
            SELECT
                id,
                owner_id,
                name,
                status
            FROM items
            WHERE id = :itemId
                AND owner_id = :ownerId
            FOR UPDATE
            """;

    private static final String FIND_CONFLICT = """

            SELECT
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM loan_records
                        WHERE item_id = :itemId
                            AND status IN (
                                'approved'
                                'borrowed'
                            )
                    )
                    THEN 'ACTIVE_LOAN'

                    WHEN EXISTS (
                        SELECT 1
                        FROM loan_records
                        WHERE item_id = :itemId
                            AND status = 'returned'
                            AND returned > :borrowedAt
                    )
                    THEN 'HISTORY_OVERLAP'

                    ELSE 'NONE'

                END AS conflict_type
            """;

    private final DatabaseClient databaseClient;

    public R2dbcManualLoanReader(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<ManualLoanItem> lockOwnedItem(
            ItemId itemId,
            LenderId lenderId
    ) {
        Objects.requireNonNull(itemId, "itemId must not be null");
        Objects.requireNonNull(lenderId, "lenderId must not be null");

        return databaseClient
                .sql(LOCK_OWNED_ITEM)
                .bind("itemId", itemId.value())
                .bind("lenderId", lenderId.value())
                .map(((row, metadata) -> new ManualLoanItem(ItemId.of(
                        Objects.requireNonNull(row.get("id", Long.class))),
                        LenderId.of(Objects.requireNonNull(
                                row.get("owner_id", Long.class
                                ))),
                        ItemNameSnapshot.of(Objects.requireNonNull(
                                row.get("name", String.class
                                ))),
                        "available".equals(row.get("status", String.class)))))
                .one();
    }

    @Override
    public Mono<ManualLoanConflict> findConflict(
            ItemId itemId,
            BorrowedAt borrowedAt
    ) {
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(borrowedAt, "borrowedAt");

        return databaseClient
                .sql(FIND_CONFLICT)
                .bind("itemId", itemId.value())
                .bind("borrowed", borrowedAt.value().atOffset(ZoneOffset.UTC))
                .map((row, metadata) -> ManualLoanConflict.valueOf(
                        Objects.requireNonNull(row.get("conflict_type", String.class))
                ))
                .one()
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Missing manual loan conflict result."
                                )
                        )
                );
    }
}
