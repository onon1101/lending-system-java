package onon1101.lendingsystem.item.delete;

import java.time.Instant;
import java.time.ZoneOffset;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcDeleteItemWriter implements DeleteItemWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcDeleteItemWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> archiveOwnedItem(String itemId, long ownerId, Instant archivedAt) {
        return databaseClient
                .sql(
                        """
                                UPDATE app_item.items
                                SET status = 'archived',
                                    status_before_borrow = NULL,
                                    updated_at = :updatedAt
                                WHERE id = :publicId
                                AND owner_id = :ownerId
                                AND status NOT IN ('archived', 'sold')
                                """)
                .bind("publicId", externalIds.decode(Resource.ITEM, itemId))
                .bind("ownerId", ownerId)
                .bind("updatedAt", archivedAt.atOffset(ZoneOffset.UTC))
                .fetch()
                .rowsUpdated()
                .map(rows -> rows == 1);
    }
}
