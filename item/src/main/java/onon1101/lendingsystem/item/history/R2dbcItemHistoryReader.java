package onon1101.lendingsystem.item.history;

import java.util.List;
import onon1101.lendingsystem.item.domain.ItemId;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcItemHistoryReader implements ItemLoanHistoryReader {
    private final DatabaseClient db;
    private final ExternalIdCodec ids;
    private final LoanHistoryReader loans;

    public R2dbcItemHistoryReader(DatabaseClient db, ExternalIdCodec ids, LoanHistoryReader loans) {
        this.db = db;
        this.ids = ids;
        this.loans = loans;
    }

    @Override
    public Mono<List<ItemLoanHistoryEntry>> findVisible(String itemId, long viewerId, PageSpec page) {
        long id = ids.decode(ExternalIdCodec.Resource.ITEM, itemId);
        return db.sql("""
                SELECT owner_id FROM app_item.items
                WHERE id = :id AND status <> 'archived'
                    AND (owner_id = :viewer OR status = 'available'
                        OR (status = 'borrowed' AND status_before_borrow = 'available'))
                """)
                .bind("id", id).bind("viewer", viewerId)
                .map((row, meta) -> row.get("owner_id", Long.class)).one()
                .flatMap(owner -> loans.forOwner(ItemId.of(id), owner, page));
    }
    @Override
    public Mono<java.time.Instant> findSoldAt(String itemId, long viewerId) {
        return db.sql("""
                SELECT COALESCE(sold_at, updated_at) AS sold_at FROM app_item.items
                WHERE id = :id AND owner_id = :viewer AND status = 'sold'
                """)
                .bind("id", ids.decode(ExternalIdCodec.Resource.ITEM, itemId))
                .bind("viewer", viewerId)
                .map((row, meta) -> row.get("sold_at", java.time.OffsetDateTime.class).toInstant())
                .one();
    }

    @Override
    public Mono<java.time.LocalDate> findPurchaseDate(String itemId, long viewerId) {
        return db.sql("""
                SELECT purchase_date FROM app_item.items
                WHERE id = :id AND purchase_date IS NOT NULL AND status <> 'archived'
                    AND (owner_id = :viewer OR status = 'available'
                        OR (status = 'borrowed' AND status_before_borrow = 'available'))
                """)
                .bind("id", ids.decode(ExternalIdCodec.Resource.ITEM, itemId))
                .bind("viewer", viewerId)
                .map((row, meta) -> row.get("purchase_date", java.time.LocalDate.class))
                .one();
    }

}
