package onon1101.lendingsystem.item.uploadCover.repository;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.Optional;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcUploadCoverWriter implements UploadCoverWriter {

    private final ExternalIdCodec externalIds;
    private final DatabaseClient databaseClient;

    public R2dbcUploadCoverWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> replace(
            String itemId, long ownerId, String expectedKey, String newKey, Instant updatedAt) {
        var transaction =
                TransactionalOperator.create(
                        new R2dbcTransactionManager(databaseClient.getConnectionFactory()));

        // Serialize changes per item, including the first upload when no media row exists.
        return databaseClient
                .sql(
                        """
                        SELECT id FROM app_item.items
                        WHERE id = :itemId AND owner_id = :ownerId
                          AND status <> 'archived'
                        FOR UPDATE
                        """)
                .bind("itemId", externalIds.decode(Resource.ITEM, itemId))
                .bind("ownerId", ownerId)
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .flatMap(id -> replaceCover(id, expectedKey, newKey, updatedAt))
                .defaultIfEmpty(false)
                .as(transaction::transactional);
    }

    private Mono<Boolean> replaceCover(
            long id, String expectedKey, String newKey, Instant updatedAt) {
        return databaseClient
                .sql(
                        """
                        SELECT object_key FROM app_item.item_media
                        WHERE item_id = :id AND sort_order = 0 AND media_type = 'image'
                        """)
                .bind("id", id)
                .map((row, metadata) -> Optional.of(row.get("object_key", String.class)))
                .one()
                .defaultIfEmpty(Optional.empty())
                .flatMap(
                        existing -> {
                            if (!Objects.equals(existing.orElse(null), expectedKey)) {
                                return Mono.just(false);
                            }

                            var query =
                                    expectedKey == null
                                            ? databaseClient.sql(
                                                    """
                                    INSERT INTO app_item.item_media
                                        (item_id, media_type, object_key, sort_order,
                                         created_at, updated_at)
                                    VALUES (:id, 'image', :newKey, 0,
                                            :updatedAt, :updatedAt)
                                    """)
                                            : databaseClient
                                                    .sql(
                                                            """
                                    UPDATE app_item.item_media
                                    SET object_key = :newKey,
                                        updated_at = GREATEST(updated_at, :updatedAt)
                                    WHERE item_id = :id AND sort_order = 0
                                      AND media_type = 'image' AND object_key = :expectedKey
                                    """)
                                                    .bind("expectedKey", expectedKey);

                            return query.bind("id", id)
                                    .bind("newKey", newKey)
                                    .bind("updatedAt", updatedAt.atOffset(ZoneOffset.UTC))
                                    .fetch()
                                    .rowsUpdated()
                                    .flatMap(
                                            rows -> {
                                                if (rows != 1) {
                                                    return Mono.just(false);
                                                }
                                                return databaseClient
                                                        .sql(
                                                                """
                                                UPDATE app_item.items
                                                SET updated_at = GREATEST(updated_at, :updatedAt)
                                                WHERE id = :id
                                                """)
                                                        .bind("id", id)
                                                        .bind(
                                                                "updatedAt",
                                                                updatedAt.atOffset(ZoneOffset.UTC))
                                                        .fetch()
                                                        .rowsUpdated()
                                                        .thenReturn(true);
                                            });
                        });
    }
}
