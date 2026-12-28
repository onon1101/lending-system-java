package onon1101.lendingsystem.order.manual;

import java.time.ZoneOffset;
import java.util.Objects;
import onon1101.lendingsystem.order.domain.BorrowedAt;
import onon1101.lendingsystem.order.domain.ReturnedAt;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.ItemNameSnapshot;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.manual.port.ManualLoanReader;
import onon1101.lendingsystem.order.port.LoanItemLocker;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcManualLoanReader implements ManualLoanReader {
    private static final String FIND_CONFLICT = """
            SELECT CASE
                WHEN EXISTS (
                    SELECT 1 FROM app_order.loan_records
                    WHERE item_id = :itemId AND status IN ('approved', 'borrowed')
                ) THEN 'ACTIVE_LOAN'
                WHEN EXISTS (
                    SELECT 1 FROM app_order.loan_records
                    WHERE item_id = :itemId AND status = 'returned'
                        AND returned_at > :borrowedAt
                ) THEN 'HISTORY_OVERLAP'
                ELSE 'NONE'
            END AS conflict_type
            """;

    private static final String FIND_HISTORY_CONFLICT = """
            SELECT CASE WHEN EXISTS (
                SELECT 1 FROM app_order.loan_records
                WHERE item_id = :itemId
                  AND status IN ('borrowed', 'returned')
                  AND borrowed_at < :returnedAt
                  AND (returned_at IS NULL OR returned_at > :borrowedAt)
            ) THEN 'HISTORY_OVERLAP' ELSE 'NONE' END AS conflict_type
            """;

    private final LoanItemLocker items;
    private final DatabaseClient databaseClient;

    public R2dbcManualLoanReader(DatabaseClient databaseClient, LoanItemLocker items) {
        this.items = items;
        this.databaseClient = Objects.requireNonNull(databaseClient);
    }

    @Override
    public Mono<ManualLoanItem> lockOwnedItem(ItemId itemId, LenderId lenderId) {
        return items.lockOwned(itemId, lenderId)
                .map(item -> new ManualLoanItem(item.id(), item.owner(),
                        ItemNameSnapshot.of(item.name()), "available".equals(item.status())));
    }

    @Override
    public Mono<ManualLoanConflict> findConflict(ItemId itemId, BorrowedAt borrowedAt, ReturnedAt returnedAt) {
        var query = databaseClient.sql(returnedAt == null ? FIND_CONFLICT : FIND_HISTORY_CONFLICT);
        if (returnedAt != null) {
            query = query.bind("returnedAt", returnedAt.value().atOffset(ZoneOffset.UTC));
        }
        return query
                .bind("itemId", itemId.value())
                .bind("borrowedAt", borrowedAt.value().atOffset(ZoneOffset.UTC))
                .map((row, metadata) -> ManualLoanConflict.valueOf(
                        Objects.requireNonNull(row.get("conflict_type", String.class))))
                .one()
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "Missing manual loan conflict result.")));
    }
}
