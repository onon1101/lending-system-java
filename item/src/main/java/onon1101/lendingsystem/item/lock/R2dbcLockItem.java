package onon1101.lendingsystem.item.lock;

import onon1101.lendingsystem.item.domain.ItemId;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcLockItem implements LockItemUseCase {
    private final DatabaseClient db;

    public R2dbcLockItem(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<LockedItem> lock(ItemId id, Long requiredOwnerId) {
        String owner = requiredOwnerId == null ? "" : " AND owner_id = :owner";
        var query = db.sql("SELECT owner_id, name, status FROM app_item.items WHERE id = :id"
                + owner + " FOR UPDATE").bind("id", id.value());
        if (requiredOwnerId != null) {
            query = query.bind("owner", requiredOwnerId);
        }
        return query.map((row, meta) -> new LockedItem(id, row.get("owner_id", Long.class),
                row.get("name", String.class), row.get("status", String.class))).one();
    }
}
