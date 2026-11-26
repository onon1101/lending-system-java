package onon1101.lendingsystem.auth.emailVerificationConfirm;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcValidateEmailWriter implements ValidateEmailWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    R2dbcValidateEmailWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Boolean> updateStateByPublicId(String publicId) {
        String sql =
                """
                UPDATE users
                SET email_verified = TRUE,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :userPublicId
                  AND email_verified IS DISTINCT FROM TRUE;
                """;

        return databaseClient
                .sql(sql)
                .bind("userPublicId", externalIds.decode(Resource.USER, publicId))
                .fetch()
                .rowsUpdated()
                .map(rows -> rows == 1);
    }
}
