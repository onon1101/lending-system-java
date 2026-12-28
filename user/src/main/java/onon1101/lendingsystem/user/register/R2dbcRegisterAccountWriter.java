package onon1101.lendingsystem.user.register;

import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.user.domain.UserId;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcRegisterAccountWriter implements RegisterAccountWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    private final MemberProvisioner members;

    public R2dbcRegisterAccountWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds,
                                      MemberProvisioner members) {
        this.members = members;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<RegisterAccount> registerAccount(
            String username, String passwordHash, String email) {
        return databaseClient
                .sql(
                        """
                        INSERT INTO app_user.users (username, email, email_verified)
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
                                members.provision(UserId.of(userId), username, passwordHash)
                                        .thenReturn(
                                                new RegisterAccount(
                                                        userId,
                                                        externalIds.encode(Resource.USER, userId))));
    }

    private static <T> T require(T value) {
        if (value == null) throw new IllegalStateException("Generated id was null");
        return value;
    }
}
