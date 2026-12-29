package onon1101.lendingsystem.item.loanState;

import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcItemLoanState implements ItemLoanStateUseCase {
    private final DatabaseClient db;

    public R2dbcItemLoanState(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> markBorrowed(long itemId, long ownerId, Instant occurredAt) {
        return update("""
                UPDATE app_item.items
                SET status_before_borrow = status,
                    status = 'borrowed',
                    updated_at = GREATEST(updated_at, :occurredAt)
                WHERE id = :itemId AND owner_id = :ownerId
                    AND status IN ('available', 'unavailable')
                """, itemId, ownerId, occurredAt);
    }

    @Override
    public Mono<Void> restoreAfterReturn(long itemId, long ownerId, Instant occurredAt) {
        // Preserve explicit unavailability or archival made while the loan was open.
        return update("""
                UPDATE app_item.items
                SET status = CASE WHEN status = 'borrowed'
                        THEN COALESCE(status_before_borrow, 'available') ELSE status END,
                    status_before_borrow = NULL,
                    updated_at = GREATEST(updated_at, :occurredAt)
                WHERE id = :itemId AND owner_id = :ownerId
                """, itemId, ownerId, occurredAt);
    }

    private Mono<Void> update(String sql, long itemId, long ownerId, Instant occurredAt) {
        return db.sql(sql)
                .bind("itemId", itemId)
                .bind("ownerId", ownerId)
                .bind("occurredAt", occurredAt.atOffset(ZoneOffset.UTC))
                .fetch().rowsUpdated()
                .flatMap(rows -> rows == 1L ? Mono.<Void>empty()
                        : Mono.error(new IllegalStateException(
                                "Unable to synchronize loan state for item " + itemId)));
    }
}
