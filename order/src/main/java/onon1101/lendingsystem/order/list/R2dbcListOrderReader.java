package onon1101.lendingsystem.order.list;

import io.r2dbc.spi.Row;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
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
                item.id AS item_id,
                loan.item_name_snapshot,
                borrower.id AS borrower_id,
                borrower.username AS borrower_username,
                lender.id AS lender_id,
                lender.username AS lender_username,
                loan.status,
                loan.planned_borrow_date,
                loan.planned_return_date,
                loan.requested_at
            FROM loan_records AS loan
            INNER JOIN items AS item ON item.id = loan.item_id
            INNER JOIN users AS borrower ON borrower.id = loan.borrower_id
            INNER JOIN users AS lender ON lender.id = loan.lender_id
            """;

    private static final String ORDER_AND_PAGINATION =
            """
            ORDER BY loan.requested_at DESC, loan.id DESC
            LIMIT :limit
            OFFSET :offset
            """;

    private final DatabaseClient databaseClient;

    public R2dbcListOrderReader(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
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

        String sql = SELECT_ORDERS + participantCondition + statusCondition + "\n" + ORDER_AND_PAGINATION;

        DatabaseClient.GenericExecuteSpec statement =
                databaseClient
                        .sql(sql)
                        .bind("userId", userId)
                        .bind("limit", query.pagination().fetchLimit())
                        .bind("offset", query.pagination().offset());

        if (query.status() != null) {
            statement = statement.bind("status", query.status());
        }

        return statement.map((row, metadata) -> mapOrder(row)).all();
    }

    private ListedOrder mapOrder(Row row) {
        return new ListedOrder(
                externalIds.encode(Resource.LOAN, required(row, "order_id", Long.class)),
                externalIds.encode(Resource.ITEM, required(row, "item_id", Long.class)),
                required(row, "item_name_snapshot", String.class),
                externalIds.encode(Resource.USER, required(row, "borrower_id", Long.class)),
                required(row, "borrower_username", String.class),
                externalIds.encode(Resource.USER, required(row, "lender_id", Long.class)),
                required(row, "lender_username", String.class),
                required(row, "status", String.class),
                row.get("planned_borrow_date", LocalDate.class),
                row.get("planned_return_date", LocalDate.class),
                requiredInstant(row, "requested_at"));
    }

    private static Instant requiredInstant(Row row, String column) {
        return required(row, column, OffsetDateTime.class).toInstant();
    }

    private static <T> T required(Row row, String column, Class<T> type) {
        return Objects.requireNonNull(
                row.get(column, type), "Required order column was null: " + column);
    }
}
