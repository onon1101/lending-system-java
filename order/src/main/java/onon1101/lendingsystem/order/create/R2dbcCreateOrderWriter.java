package onon1101.lendingsystem.order.create;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public class R2dbcCreateOrderWriter implements CreateOrderWriter {

    private final ExternalIdCodec externalIds;

    private final DatabaseClient databaseClient;

    public R2dbcCreateOrderWriter(DatabaseClient databaseClient, ExternalIdCodec externalIds) {
        this.externalIds = externalIds;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<String> create(NewOrder order) {
        OffsetDateTime requestedAt = order.requestedAt().atOffset(ZoneOffset.UTC);

        return databaseClient
                .sql(
                        """
                        INSERT INTO app_order.loan_records (
                            item_id,
                            borrower_id,
                            lender_id,
                            item_name_snapshot,
                            status,
                            planned_borrow_date,
                            planned_return_date,
                            requested_at,
                            created_at,
                            updated_at
                        )
                        VALUES (
                            :itemId,
                            :borrowerId,
                            :lenderId,
                            :itemNameSnapshot,
                            :status,
                            :plannedBorrowDate,
                            :plannedReturnDate,
                            :requestedAt,
                            :createdAt,
                            :updatedAt
                        )
                        ON CONFLICT (item_id, borrower_id)
                            WHERE status IN ('pending', 'approved', 'borrowed')
                        DO NOTHING
                        RETURNING id
                        """)
                .bind("itemId", order.itemId())
                .bind("borrowerId", order.borrowerId())
                .bind("lenderId", order.lenderId())
                .bind("itemNameSnapshot", order.itemNameSnapshot())
                .bind("status", CreateOrderResult.Status.PENDING.value())
                .bind("plannedBorrowDate", order.plannedBorrowDate())
                .bind("plannedReturnDate", order.plannedReturnDate())
                .bind("requestedAt", requestedAt)
                .bind("createdAt", requestedAt)
                .bind("updatedAt", requestedAt)
                .map(
                        (row, metadata) ->
                                externalIds.encode(
                                        Resource.LOAN,
                                        java.util.Objects.requireNonNull(
                                                row.get("id", Long.class))))
                .one();
    }
}
