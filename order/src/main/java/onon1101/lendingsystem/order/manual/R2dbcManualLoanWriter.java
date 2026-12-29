package onon1101.lendingsystem.order.manual;

import java.time.ZoneOffset;
import java.util.Objects;

import onon1101.lendingsystem.order.domain.ManualLoan;
import onon1101.lendingsystem.order.manual.port.ManualLoanWriter;

import org.springframework.r2dbc.core.DatabaseClient;
import onon1101.lendingsystem.order.port.LoanItemStateWriter;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

@Repository
public class R2dbcManualLoanWriter
        implements ManualLoanWriter {

    private static final String INSERT_MANUAL_LOAN = """
            INSERT INTO app_order.loan_records (
                item_id,
                lender_id,
                borrower_id,
                borrower_ref_id,
                borrower_name_snapshot,
                item_name_snapshot,
                source,
                status,
                request_note,
                manual_note,
                requested_at,
                approved_at,
                borrowed_at,
                returned_at,
                closed_at,
                planned_borrow_date,
                planned_return_date,
                created_at,
                updated_at,
                version
            )
            VALUES (
                :itemId,
                :lenderId,
                NULL,
                :borrowerRefId,
                :borrowerNameSnapshot,
                :itemNameSnapshot,
                :source,
                :status,
                '',
                :manualNote,
                NULL,
                NULL,
                :borrowedAt,
                :returnedAt,
                :returnedAt,
                NULL,
                NULL,
                :createdAt,
                :updatedAt,
                0
            )
            """;

    private final DatabaseClient databaseClient;
    private final LoanItemStateWriter itemStates;

    public R2dbcManualLoanWriter(
            DatabaseClient databaseClient,
            LoanItemStateWriter itemStates
    ) {
        this.itemStates = itemStates;
        this.databaseClient = Objects.requireNonNull(
                databaseClient,
                "DatabaseClient must not be null."
        );
    }

    @Override
    public Mono<Long> insert(ManualLoan loan) {
        Objects.requireNonNull(loan, "loan");

        var createdAt = loan.createdAt()
                .atOffset(ZoneOffset.UTC);

        var borrowedAt = loan.borrowedAt()
                .value()
                .atOffset(ZoneOffset.UTC);

        var borrower = loan.borrower();

        var statement = databaseClient
                .sql(INSERT_MANUAL_LOAN)
                .filter(sql ->
                        sql.returnGeneratedValues("id")
                )
                .bind(
                        "itemId",
                        loan.itemId().value()
                )
                .bind(
                        "lenderId",
                        loan.lenderId().value()
                )
                .bind(
                        "borrowerRefId",
                        borrower.borrowerRefId().value()
                )
                .bind(
                        "borrowerNameSnapshot",
                        borrower.nameSnapshot().value()
                )
                .bind(
                        "itemNameSnapshot",
                        loan.itemNameSnapshot().value()
                )
                .bind(
                        "source",
                        loan.source().value()
                )
                .bind(
                        "status",
                        loan.status().value()
                )
                .bind(
                        "manualNote",
                        loan.note().value()
                )
                .bind(
                        "borrowedAt",
                        borrowedAt
                )
                .bind(
                        "createdAt",
                        createdAt
                )
                .bind(
                        "updatedAt",
                        createdAt
                );

        // A returned loan closes at the actual return time.
        statement = loan.returnedAt() == null
                ? statement.bindNull("returnedAt", java.time.OffsetDateTime.class)
                : statement.bind("returnedAt", loan.returnedAt().atOffset(ZoneOffset.UTC));

        return statement
                .map((row, metadata) ->
                        Objects.requireNonNull(
                                row.get(0, Long.class),
                                "Generated loan ID must not be null."
                        )
                )
                .one()
                .flatMap(id -> loan.returnedAt() != null ? Mono.just(id)
                        : itemStates.markBorrowed(loan.itemId().value(), loan.lenderId().value(), loan.createdAt())
                                .thenReturn(id))
                .switchIfEmpty(
                        Mono.error(
                                new IllegalStateException(
                                        "Manual loan insert returned no ID."
                                )
                        )
                );
    }
}
