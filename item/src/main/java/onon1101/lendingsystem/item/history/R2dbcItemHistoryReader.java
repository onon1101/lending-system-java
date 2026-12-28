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
                    AND (owner_id = :viewer OR status = 'available')
                """)
                .bind("id", id).bind("viewer", viewerId)
                .map((row, meta) -> row.get("owner_id", Long.class)).one()
                .flatMap(owner -> loans.forOwner(ItemId.of(id), owner, page));
    }
}
