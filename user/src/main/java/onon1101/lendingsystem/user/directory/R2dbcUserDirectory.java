package onon1101.lendingsystem.user.directory;

import java.util.Collection;
import java.util.Map;
import onon1101.lendingsystem.user.domain.UserId;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcUserDirectory implements UserDirectoryUseCase {
    private static final String ACCOUNT = "SELECT id, username, email, status FROM app_user.users WHERE ";
    private final DatabaseClient db;

    public R2dbcUserDirectory(DatabaseClient db) {
        this.db = db;
    }

    private Mono<Account> account(DatabaseClient.GenericExecuteSpec query) {
        return query.map((r, m) -> new Account(UserId.of(r.get("id", Long.class)),
                r.get("username", String.class), r.get("email", String.class),
                r.get("status", String.class))).one();
    }

    @Override
    public Mono<Account> byId(UserId id) {
        return account(db.sql(ACCOUNT + "id = :id").bind("id", id.value()));
    }

    @Override
    public Mono<Account> activeByUsername(String username) {
        return account(db.sql(ACCOUNT + "username = :name AND status = 'active'").bind("name", username));
    }

    @Override
    public Mono<Account> activeByEmail(String email, boolean verified) {
        return account(db.sql(ACCOUNT + "email = :email AND email_verified = :verified AND status = 'active'")
                .bind("email", email).bind("verified", verified));
    }

    @Override
    public Mono<Map<UserId, Profile>> profiles(Collection<UserId> ids) {
        if (ids.isEmpty()) return Mono.just(Map.of());
        return db.sql("SELECT id, username, status FROM app_user.users WHERE id IN (:ids)")
                .bind("ids", ids.stream().map(UserId::value).distinct().toList())
                .map((r, m) -> Map.entry(UserId.of(r.get("id", Long.class)),
                        new Profile(r.get("username", String.class), "active".equals(r.get("status", String.class)))))
                .all().collectMap(Map.Entry::getKey, Map.Entry::getValue);
    }

    @Override
    public Mono<Boolean> verifyEmail(UserId id) {
        return db.sql("""
                UPDATE app_user.users SET email_verified = TRUE, updated_at = CURRENT_TIMESTAMP
                WHERE id = :id AND email_verified IS DISTINCT FROM TRUE
                """).bind("id", id.value()).fetch().rowsUpdated().map(rows -> rows == 1);
    }
}
