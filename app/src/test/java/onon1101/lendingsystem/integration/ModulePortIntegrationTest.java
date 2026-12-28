package onon1101.lendingsystem.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import onon1101.lendingsystem.auth.authorization.PermissionReader;
import onon1101.lendingsystem.auth.emailVerificationConfirm.ValidateEmailWriter;
import onon1101.lendingsystem.auth.emailVerificationResend.EmailVerificationAccountReader;
import onon1101.lendingsystem.auth.forgotPassword.ForgotPasswordAccountReader;
import onon1101.lendingsystem.auth.login.LoginAccountReader;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.item.history.ItemLoanHistoryReader;
import onon1101.lendingsystem.item.publicList.PublicListItemReader;
import onon1101.lendingsystem.item.publicList.PublicListItemsQuery;
import onon1101.lendingsystem.item.publicList.PublicListedItem;
import onon1101.lendingsystem.order.list.ListOrderQuery;
import onon1101.lendingsystem.order.list.ListOrderReader;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import onon1101.lendingsystem.user.register.RegisterAccountWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;

@SpringBootTest
class ModulePortIntegrationTest {
    @Autowired DatabaseClient db;
    @Autowired TransactionalOperator tx;
    @Autowired ExternalIdCodec ids;

    @Test
    void provisioningAndVerificationShareTheRegistrationTransaction(
            @Autowired RegisterAccountWriter registration, @Autowired LoginAccountReader login,
            @Autowired PermissionReader permissions, @Autowired ValidateEmailWriter verify,
            @Autowired EmailVerificationAccountReader pending, @Autowired ForgotPasswordAccountReader reset) {
        String email = "porttest@example.com";
        tx.execute(status -> {
            status.setRollbackOnly();
            return registration.registerAccount("porttest", "test-hash", email).single()
                    .flatMap(user -> login.findByUsername("porttest").single()
                            .doOnNext(account -> assertEquals("test-hash", account.passwordHash()))
                            .then(permissions.hasPermission(user.privateUserId(), "item:read"))
                            .doOnNext(allowed -> assertTrue(allowed))
                            .then(pending.findPendingByEmail(email).single())
                            .then(verify.updateStateByPublicId(user.publicUserId()))
                            .doOnNext(changed -> assertTrue(changed))
                            .then(reset.findByEmail(email).single()));
        }).single().block();
        assertNull(login.findByUsername("porttest").block());
        assertEquals(0L, db.sql("SELECT count(*) FROM app_user.users WHERE username = 'porttest'")
                .map((r, m) -> r.get(0, Long.class)).one().block());
    }

    @Test
    void paginatesAfterFilteringInactiveOwners(@Autowired PublicListItemReader items) {
        var query = new PublicListItemsQuery(new PageSpec(1, 1));
        var names = tx.execute(status -> {
            status.setRollbackOnly();
            return seed().then(db.sql("""
                    INSERT INTO app_item.items (id, owner_id, name, created_at)
                    SELECT 1000 + X, 702, 'suspended', CURRENT_TIMESTAMP
                    FROM SYSTEM_RANGE(1, 128)
                    """).then()).thenMany(items.findAllPublicItems(query)).map(PublicListedItem::name);
        }).collectList().block();
        assertEquals(List.of("second", "third"), names);
    }

    @Test
    void joinsParticipantNamesAndRestrictsHistoryToVisibleItems(
            @Autowired ItemLoanHistoryReader history, @Autowired ListOrderReader orders) {
        var page = new PageSpec(0, 10);
        var item = ids.encode(ExternalIdCodec.Resource.ITEM, 801L);
        tx.execute(status -> {
            status.setRollbackOnly();
            return seed().then(db.sql("""
                    INSERT INTO app_borrower.borrowers (id, owner_id, display_name)
                    VALUES (901, 701, 'Guest')
                    """).then()).then(db.sql("""
                    INSERT INTO app_order.loan_records (item_id, lender_id, borrower_id, item_name_snapshot)
                    VALUES (801, 701, 702, 'third')
                    """).then()).then(db.sql("""
                    INSERT INTO app_order.loan_records (item_id, lender_id, borrower_ref_id, borrower_name_snapshot,
                            item_name_snapshot, source, status, requested_at, borrowed_at)
                    VALUES (801, 701, 901, 'Guest', 'third', 'manual', 'borrowed', NULL, CURRENT_TIMESTAMP)
                    """).then())
                    .then(orders.findForUser(701, new ListOrderQuery(ListOrderQuery.Role.LENDER, null, page))
                            .collectList().doOnNext(rows -> {
                                assertEquals(2, rows.size());
                                var manual = rows.stream().filter(o -> o.source().equals("manual")).findFirst().orElseThrow();
                                assertEquals("Guest", manual.borrowerDisplayName());
                                assertNull(manual.borrowerId());
                                assertNull(manual.requestedAt());
                                assertEquals(ids.encode(ExternalIdCodec.Resource.BORROWER, 901L), manual.borrowerRefId());
                                var order = rows.stream().filter(o -> o.source().equals("request")).findFirst().orElseThrow();
                                assertEquals("membera", order.lenderUsername());
                                assertEquals("memberb", order.borrowerUsername());
                                assertEquals("memberb", order.borrowerDisplayName());
                            }))
                    .then(history.findVisible(item, 702, page).single())
                    .doOnNext(entries -> assertEquals("Guest", entries.getFirst().borrowerUsername()))
                    .then(db.sql("UPDATE app_item.items SET status = 'unavailable' WHERE id = 801").then())
                    .then(history.findVisible(item, 702, page).hasElement())
                    .doOnNext(found -> assertFalse(found))
                    .then(history.findVisible(item, 701, page).single())
                    .doOnNext(entries -> assertEquals("Guest", entries.getFirst().borrowerUsername()));
        }).single().block();
    }

    private reactor.core.publisher.Mono<Void> seed() {
        return db.sql("""
                INSERT INTO app_user.users (id, username, email, status) VALUES
                    (701, 'membera', 'membera@example.com', 'active'),
                    (702, 'memberb', 'memberb@example.com', 'suspended')
                """).then().then(db.sql("""
                INSERT INTO app_item.items (id, owner_id, name) VALUES
                    (801, 701, 'third'), (802, 701, 'second'), (803, 702, 'hidden'), (804, 701, 'first')
                """).then());
    }
}
