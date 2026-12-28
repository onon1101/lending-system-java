package onon1101.lendingsystem.auth.registration;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcMemberProvisioner implements ProvisionMemberUseCase {
    private final DatabaseClient databaseClient;

    public R2dbcMemberProvisioner(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Void> provision(long userId, String username, String passwordHash) {
        return createIdentity(userId, username)
                .switchIfEmpty(Mono.error(new IllegalStateException("Missing identity ID")))
                .flatMap(id -> createPassword(id, passwordHash))
                .then(assignMemberRole(userId));
    }

    private Mono<Void> assignMemberRole(long userId) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO app_auth.user_roles (user_id, role_id)
                        SELECT :userId, id
                        FROM app_auth.roles
                        WHERE code = 'MEMBER'
                        """)
                .bind("userId", userId)
                .fetch()
                .rowsUpdated()
                .flatMap(
                        rows ->
                                rows == 1
                                        ? Mono.<Void>empty()
                                        : Mono.error(
                                                new IllegalStateException(
                                                        "Failed to assign MEMBER role")));
    }

    private Mono<Long> createIdentity(long userId, String username) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO app_auth.user_auth_identities
                            (user_id, provider, provider_subject)
                        VALUES (:userId, 'password', :subject)
                        """)
                .bind("userId", userId)
                .bind("subject", username)
                .filter(statement -> statement.returnGeneratedValues("id"))
                .map((row, metadata) -> require(row.get("id", Long.class)))
                .one();
    }

    private Mono<Void> createPassword(long identityId, String passwordHash) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO app_auth.user_password_credentials
                            (auth_identity_id, password_hash)
                        VALUES (:identityId, :passwordHash)
                        """)
                .bind("identityId", identityId)
                .bind("passwordHash", passwordHash)
                .fetch()
                .rowsUpdated()
                .flatMap(
                        rows ->
                                rows == 1
                                        ? Mono.<Void>empty()
                                        : Mono.error(
                                                new IllegalStateException(
                                                        "Failed to create password credential")));
    }

    private static <T> T require(T value) {
        if (value == null) throw new IllegalStateException("Generated id was null");
        return value;
    }
}
