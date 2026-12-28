package onon1101.lendingsystem.order.history;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.port.ParticipantNames;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcLoanHistory implements LoanHistoryUseCase {
    private final DatabaseClient db;
    private final ParticipantNames participants;

    public R2dbcLoanHistory(DatabaseClient db, ParticipantNames participants) {
        this.db = db;
        this.participants = participants;
    }

    private record Loan(long id, Long borrower, String snapshot, String status, Instant start, Instant end) {}

    @Override
    public Mono<List<Entry>> forLender(ItemId item, LenderId lender, PageSpec page) {
        return db.sql("""
                SELECT id, borrower_id, borrower_name_snapshot, status, borrowed_at, returned_at
                FROM app_order.loan_records
                WHERE item_id = :item AND lender_id = :lender AND borrowed_at IS NOT NULL
                ORDER BY borrowed_at DESC, id DESC LIMIT :limit OFFSET :offset
                """)
                .bind("item", item.value()).bind("lender", lender.value())
                .bind("limit", page.fetchLimit()).bind("offset", page.offset())
                .map((r, m) -> {
                    var end = r.get("returned_at", OffsetDateTime.class);
                    return new Loan(r.get("id", Long.class), r.get("borrower_id", Long.class),
                            r.get("borrower_name_snapshot", String.class), r.get("status", String.class),
                            r.get("borrowed_at", OffsetDateTime.class).toInstant(),
                            end == null ? null : end.toInstant());
                }).all().collectList().flatMap(loans -> {
                    var users = loans.stream().map(Loan::borrower).filter(Objects::nonNull).distinct().toList();
                    return participants.findNames(users).map(names -> loans.stream().map(loan ->
                            new Entry(loan.id(), loan.borrower() == null ? loan.snapshot() :
                                    names.getOrDefault(loan.borrower(), loan.snapshot()),
                                    loan.status(), loan.start(), loan.end())).toList());
                });
    }
}
