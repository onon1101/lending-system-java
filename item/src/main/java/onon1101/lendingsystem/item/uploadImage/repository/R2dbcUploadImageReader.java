package onon1101.lendingsystem.item.uploadImage.repository;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcUploadImageReader implements UploadImageReader {

    private final ExternalIdCodec externalIds;
    private final DatabaseClient databaseClient;

    public R2dbcUploadImageReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> isOwnedItem(String itemId, long ownerId) {
        return databaseClient
                .sql(
                        """
                        SELECT id FROM app_item.items
                        WHERE id = :itemId
                          AND owner_id = :ownerId
                          AND status <> 'archived'
                        """)
                .bind("itemId", externalIds.decode(Resource.ITEM, itemId))
                .bind("ownerId", ownerId)
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .hasElement();
    }
}
