package onon1101.lendingsystem.order.list;

import io.r2dbc.spi.Row;
import onon1101.lendingsystem.order.domain.LoanSource;
import onon1101.lendingsystem.order.domain.LoanStatus;
import reactor.core.publisher.Mono;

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
                        loan.borrower_id, loan.borrower_ref_id, loan.borrower_name_snapshot, loan.source,
                        loan.lender_id,
                        loan.status,
                        loan.planned_borrow_date,
                        loan.planned_return_date,
                        loan.requested_at, loan.borrowed_at, loan.returned_at, loan.created_at
                    FROM app_order.loan_records AS loan
                    """;

    private static final String ORDER_AND_PAGINATION =
            """
                    ORDER BY COALESCE(loan.requested_at, loan.borrowed_at, loan.created_at) DESC, loan.id DESC
                    LIMIT :limit
                    OFFSET :offset
                    """;

    private final DatabaseClient databaseClient;

    private final ParticipantNames participants;

    public R2dbcListOrderReader(DatabaseClient databaseClient,
                                ExternalIdCodec externalIds,
                                ParticipantNames participants) {
        this.participants = participants;
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Flux<ListedOrder> findForUser(long userId, ListOrderQuery query) {
        String participantCondition =
                switch (query.role()) {
                    case BORROWER ->
                            " WHERE loan.borrower_id = :userId AND loan" +
                                    ".source = 'request'";

                    case LENDER -> " WHERE loan.lender_id = :userId";

                    case ALL -> """
                            WHERE (
                                loan.lender_id = :userId
                                OR (loan.borrower_id = :userId AND loan.source = 'request')
                            )
                            """;
                };

        String statusCondition = query.status() == null ? "" : " AND loan" +
                ".status = :status";

        String sql =
                SELECT_ORDERS + participantCondition + statusCondition + "\n" + ORDER_AND_PAGINATION;

        DatabaseClient.GenericExecuteSpec statement =
                databaseClient
                        .sql(sql)
                        .bind("userId", userId)
                        .bind("limit", query
                                .pagination()
                                .fetchLimit())
                        .bind("offset", query
                                .pagination()
                                .offset());

        if (query.status() != null) {
            statement = statement.bind("status", query.status());
        }

        return statement
                .map((row, metadata) -> readLoan(row))
                .all()
                .collectList()
                .flatMapMany(loans -> {
                    if (loans.isEmpty()) return Flux.empty();
                    var ids = loans
                            .stream()
                            .flatMap(l -> Stream.of(l.borrower(), l.lender()))
                            .filter(Objects::nonNull)
                            .distinct()
                            .toList();
                    return participants
                            .findNames(ids)
                            .switchIfEmpty(Mono.error(new IllegalStateException(
                                    "Missing participant names.")))
                            .flatMapMany(names -> Flux
                                    .fromIterable(loans)
                                    .map(l -> render(l, names, roleForLoan(l, userId, query.role()))));
                });
    }

    private record Loan(long id, long item, String name, Long borrower,
                        Long ref, String snapshot,
                        long lender, LoanSource source, LoanStatus status,
                        LocalDate start, LocalDate end,
                        Instant requested, Instant borrowed, Instant returned,
                        Instant created) {
    }

    private Loan readLoan(Row row) {
        return new Loan(required(row, "order_id", Long.class),
                required(row, "item_id", Long.class),
                required(row, "item_name_snapshot", String.class),
                row.get("borrower_id", Long.class),
                row.get("borrower_ref_id", Long.class),
                row.get("borrower_name_snapshot", String.class),
                required(row, "lender_id", Long.class),
                LoanSource.fromValue(required(row, "source", String.class)),
                LoanStatus.fromValue(required(row, "status", String.class)),
                row.get("planned_borrow_date", LocalDate.class),
                row.get("planned_return_date", LocalDate.class),
                optionalInstant(row, "requested_at"),
                optionalInstant(row, "borrowed_at"),
                optionalInstant(row, "returned_at"),
                required(row, "created_at", OffsetDateTime.class).toInstant());
    }

    private static ListOrderQuery.Role roleForLoan(
            Loan loan, long userId, ListOrderQuery.Role requestedRole) {
        if (requestedRole != ListOrderQuery.Role.ALL) return requestedRole;
        return loan.lender() == userId ? ListOrderQuery.Role.LENDER : ListOrderQuery.Role.BORROWER;
    }

    private ListedOrder render(Loan loan, Map<Long, String> names,
                               ListOrderQuery.Role role) {
        String username = loan.borrower() == null ? null :
                Objects.requireNonNull(
                names.get(loan.borrower()));
        String display = BorrowerDisplayNameResolver.resolve(
                role, loan.source(), loan.status(), username, loan.snapshot());
        String ref = role == ListOrderQuery.Role.LENDER && loan.ref() != null
                ? externalIds.encode(Resource.BORROWER, loan.ref()) : null;
        return new ListedOrder(role.name().toLowerCase(java.util.Locale.ROOT), externalIds.encode(Resource.LOAN, loan.id()),
                externalIds.encode(Resource.ITEM, loan.item()), loan.name(),
                loan.borrower() == null ? null : externalIds.encode(
                        Resource.USER, loan.borrower()),
                ref, username, display,
                externalIds.encode(Resource.USER, loan.lender()),
                Objects.requireNonNull(names.get(loan.lender())), loan
                .source()
                .value(), loan
                .status()
                .value(),
                loan.start(), loan.end(), loan.requested(), loan.borrowed(),
                loan.returned(), loan.created());
    }

    private static Instant optionalInstant(Row row, String column) {
        var value = row.get(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static <T> T required(Row row, String column, Class<T> type) {
        return Objects.requireNonNull(
                row.get(column, type),
                "Required order column was null: " + column);
    }
}
