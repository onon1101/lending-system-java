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
    public Mono<List<ItemLoanHistoryEntry>> findForOwner(String itemId, long ownerId, PageSpec page) {
        long id = ids.decode(ExternalIdCodec.Resource.ITEM, itemId);
        return db.sql("SELECT id FROM app_item.items WHERE id = :id AND owner_id = :owner")
                .bind("id", id).bind("owner", ownerId)
                .map((row, meta) -> ItemId.of(row.get("id", Long.class))).one()
                .flatMap(item -> loans.forOwner(item, ownerId, page));
    }
}
