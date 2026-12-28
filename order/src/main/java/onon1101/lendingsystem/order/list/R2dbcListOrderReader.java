package onon1101.lendingsystem.order.list;

import io.r2dbc.spi.Row;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.order.port.ParticipantNames;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public class R2dbcListOrderReader implements ListOrderReader {

    private final ExternalIdCodec externalIds;

    private static final String SELECT_ORDERS =
            """
            SELECT
                loan.id AS order_id,
                loan.item_id,
                loan.item_name_snapshot,
                loan.borrower_id,
                loan.lender_id,
                loan.status,
                loan.planned_borrow_date,
                loan.planned_return_date,
                loan.requested_at
            FROM app_order.loan_records AS loan
            """;

    private static final String ORDER_AND_PAGINATION =
            """
            ORDER BY loan.requested_at DESC, loan.id DESC
            LIMIT :limit
            OFFSET :offset
            """;

    private final DatabaseClient databaseClient;

    private final ParticipantNames participants;

    public R2dbcListOrderReader(DatabaseClient databaseClient, ExternalIdCodec externalIds,
                                ParticipantNames participants) {
        this.participants = participants;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Flux<ListedOrder> findForUser(long userId, ListOrderQuery query) {
        String participantCondition =
                switch (query.role()) {
                    case BORROWER -> " WHERE loan.borrower_id = :userId";
                    case LENDER -> " WHERE loan.lender_id = :userId";
                };

        String statusCondition = query.status() == null ? "" : " AND loan.status = :status";

        String sql = SELECT_ORDERS + participantCondition + " AND loan.borrower_id IS NOT NULL" + statusCondition + "\n" + ORDER_AND_PAGINATION;

        DatabaseClient.GenericExecuteSpec statement =
                databaseClient
                        .sql(sql)
                        .bind("userId", userId)
                        .bind("limit", query.pagination().fetchLimit())
                        .bind("offset", query.pagination().offset());

        if (query.status() != null) {
            statement = statement.bind("status", query.status());
        }

        return statement.map((row, metadata) -> readLoan(row)).all().collectList()
                .flatMapMany(loans -> {
                    if (loans.isEmpty()) return Flux.empty();
                    var ids = loans.stream().flatMap(l -> Stream.of(l.borrower(), l.lender())).distinct().toList();
                    return participants.findNames(ids)
                            .flatMapMany(names -> Flux.fromIterable(loans).map(l -> render(l, names)));
                });
    }

    private record Loan(long id, long item, String name, long borrower, long lender,
                        String status, LocalDate start, LocalDate end, Instant requested) {}

    private Loan readLoan(Row row) {
        return new Loan(required(row, "order_id", Long.class), required(row, "item_id", Long.class),
                required(row, "item_name_snapshot", String.class), required(row, "borrower_id", Long.class),
                required(row, "lender_id", Long.class), required(row, "status", String.class),
                row.get("planned_borrow_date", LocalDate.class), row.get("planned_return_date", LocalDate.class),
                requiredInstant(row, "requested_at"));
    }

    private ListedOrder render(Loan loan, Map<Long, String> names) {
        return new ListedOrder(externalIds.encode(Resource.LOAN, loan.id()),
                externalIds.encode(Resource.ITEM, loan.item()), loan.name(),
                externalIds.encode(Resource.USER, loan.borrower()), Objects.requireNonNull(names.get(loan.borrower())),
                externalIds.encode(Resource.USER, loan.lender()), Objects.requireNonNull(names.get(loan.lender())),
                loan.status(), loan.start(), loan.end(), loan.requested());
    }

    private static Instant requiredInstant(Row row, String column) {
        return required(row, column, OffsetDateTime.class).toInstant();
    }

    private static <T> T required(Row row, String column, Class<T> type) {
        return Objects.requireNonNull(
                row.get(column, type), "Required order column was null: " + column);
    }
}
