package onon1101.lendingsystem.infrastructure.persistence.r2dbc;

import onon1101.lendingsystem.application.idempotency.IdempotencyRecord;
import onon1101.lendingsystem.application.idempotency.IdempotencyRepository;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
public class R2dbcIdempotencyRepository implements IdempotencyRepository {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;
    private final ObjectMapper objectMapper;

    public R2dbcIdempotencyRepository(
            DatabaseClient databaseClient, ObjectMapper objectMapper, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Boolean> tryAcquire(
            long actorId, String operation, String key, String requestHash) {
        String sql =
                """
            INSERT INTO app_platform.idempotency_records (
                actor_id,
                operation,
                idempotency_key,
                request_hash,
                status
            )
            VALUES (
                :actorId,
                :operation,
                :key,
                :requestHash,
                'processing'
            )
            ON CONFLICT (actor_id, operation, idempotency_key)
            DO NOTHING
            """;

        return databaseClient
                .sql(sql)
                .bind("actorId", actorId)
                .bind("operation", operation)
                .bind("key", key)
                .bind("requestHash", requestHash)
                .fetch()
                .rowsUpdated()
                .map(rows -> rows == 1);
    }

    @Override
    public Mono<IdempotencyRecord> find(long actorId, String operation, String key) {
        String sql =
                """
            SELECT request_hash, status, CAST(response_body AS TEXT) AS response_body
            FROM app_platform.idempotency_records
            WHERE actor_id = :actorId
            AND operation = :operation
            AND idempotency_key = :key
            """;

        return databaseClient
                .sql(sql)
                .bind("actorId", actorId)
                .bind("operation", operation)
                .bind("key", key)
                .map(
                        (row, metadata) ->
                                new IdempotencyRecord(
                                        require(row.get("request_hash", String.class)),
                                        require(row.get("status", String.class)),
                                        restoreResponse(
                                                operation, row.get("response_body", String.class))))
                .one();
    }

    @Override
    public Mono<Void> complete(long actorId, String operation, String key, Object response) {
        try {
            String responseJson = objectMapper.writeValueAsString(response);

            return databaseClient
                    .sql(
                            """
              UPDATE app_platform.idempotency_records
              SET status = 'completed',
                    response_body = CAST(:responseBody AS JSONB),
                    completed_at = CURRENT_TIMESTAMP
                WHERE actor_id = :actorId
                AND operation = :operation
                AND idempotency_key = :key
                AND status = 'processing'
              """)
                    .bind("actorId", actorId)
                    .bind("operation", operation)
                    .bind("key", key)
                    .bind("responseBody", responseJson)
                    .fetch()
                    .rowsUpdated()
                    .flatMap(
                            rows ->
                                    rows == 1
                                            ? Mono.<Void>empty()
                                            : Mono.error(
                                                    new IllegalStateException(
                                                            "Failed to complete idempotency record.")));
        } catch (JacksonException exception) {
            return Mono.error(
                    new IllegalStateException(
                            "Failed to serialize idempotent response.", exception));
        }
    }

    private String restoreResponse(String operation, String response) {
        if (response == null || !"item.create".equals(operation)) {
            return response;
        }

        var body = objectMapper.readTree(response);
        var itemId = body.path("itemId");
        if (itemId.isIntegralNumber()) {
            return objectMapper.writeValueAsString(
                    java.util.Map.of(
                            "itemId", externalIds.encode(Resource.ITEM, itemId.longValue())));
        }
        return response;
    }

    private static <T> T require(T value) {
        if (value == null) {
            throw new IllegalStateException("Required idempotency column was null");
        }
        return value;
    }
}
