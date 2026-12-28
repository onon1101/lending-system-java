package onon1101.lendingsystem.borrower.create;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;

import onon1101.lendingsystem.borrower.domain.BorrowerDisplayName;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;

@Repository
public class R2dbcCreateBorrowerWriter
        implements CreateBorrowerWriter {

    private static final String INSERT_BORROWER = """
            INSERT INTO app_borrower.borrowers (
                owner_id,
                user_id,
                display_name,
                created_at,
                updated_at
            )
            VALUES (
                :ownerId,
                NULL,
                :displayName,
                :createdAt,
                :updatedAt
            )
            """;

    private final DatabaseClient databaseClient;
    private final ExternalIdCodec externalIds;

    public R2dbcCreateBorrowerWriter(
            DatabaseClient databaseClient,
            ExternalIdCodec externalIds
    ) {
        this.databaseClient = databaseClient;
        this.externalIds = externalIds;
    }

    @Override
    public Mono<String> create(
            OwnerId ownerId,
            BorrowerDisplayName displayName,
            Instant now
    ) {
        return databaseClient
                .sql(INSERT_BORROWER)
                .filter(statement ->
                        statement.returnGeneratedValues("id"))
                .bind("ownerId", ownerId.value())
                .bind("displayName", displayName.value())
                .bind("createdAt", now.atOffset(ZoneOffset.UTC))
                .bind("updatedAt", now.atOffset(ZoneOffset.UTC))
                .map((row, metadata) -> {
                    Long borrowerId = Objects.requireNonNull(
                            row.get("id", Long.class)
                    );

                    return externalIds.encode(
                            ExternalIdCodec.Resource.BORROWER,
                            borrowerId
                    );
                })
                .one()
                .switchIfEmpty(Mono.error(
                        new IllegalStateException(
                                "Borrower insert did not return an ID."
                        )
                ));
    }
}
