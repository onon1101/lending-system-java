package onon1101.lendingsystem.borrower.link;

import java.time.ZoneOffset;
import onon1101.lendingsystem.borrower.domain.Borrower;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcLinkBorrowerWriter implements LinkBorrowerWriter {
    private final DatabaseClient db;

    public R2dbcLinkBorrowerWriter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> link(Borrower borrower) {
        return db.sql("""
                UPDATE app_borrower.borrowers SET user_id = :userId, updated_at = :updated
                WHERE id = :id AND owner_id = :owner AND user_id IS NULL
                """)
                .bind("userId", borrower.userId().orElseThrow().value())
                .bind("updated", borrower.updatedAt().atOffset(ZoneOffset.UTC))
                .bind("id", borrower.id().value()).bind("owner", borrower.ownerId().value())
                .fetch().rowsUpdated().flatMap(rows -> rows == 1 ? Mono.empty()
                        : Mono.error(new IllegalStateException("Locked borrower changed.")));
    }
}
