package onon1101.lendingsystem.user.register;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcRegisterAccountWriter implements RegisterAccountWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcRegisterAccountWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<RegisterAccount> registerAccount(
            String username, String passwordHash, String email) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO users (username, email, email_verified)
                        VALUES (:username, :email, FALSE)
                        """)
                .bind("username", username)
                .bind("email", email)
                .filter(statement -> statement.returnGeneratedValues("id"))
                .map((row, metadata) -> require(row.get("id", Long.class)))
                .one()
                .onErrorResume(DataIntegrityViolationException.class, ignored -> Mono.empty())
                .flatMap(
                        userId ->
                                createIdentity(userId, username)
                                        .flatMap(
                                                identityId ->
                                                        createPassword(identityId, passwordHash))
                                        .then(assignMemberRole(userId))
                                        .thenReturn(
                                                new RegisterAccount(
                                                        userId,
                                                        externalIds.encode(Resource.USER, userId))));
    }

    private Mono<Void> assignMemberRole(long userId) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO user_roles (user_id, role_id)
                        SELECT :userId, id
                        FROM roles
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
                        INSERT INTO user_auth_identities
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
                        INSERT INTO user_password_credentials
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
