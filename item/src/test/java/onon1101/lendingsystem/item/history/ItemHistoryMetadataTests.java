package onon1101.lendingsystem.item.history;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import onon1101.lendingsystem.shared.pagination.PageSpec;
import org.junit.jupiter.api.Test;

class ItemHistoryMetadataTests {
    @Test
    void purchaseAndSaleMetadataDoNotConsumeLoanPagination() {
        var base = ItemLoanHistoryResult.from(List.of(), new PageSpec(0, 10));
        var date = LocalDate.of(2026, 11, 28);
        var at = Instant.parse("2026-12-29T00:00:00Z");
        var response = ItemLoanHistoryResponse.from(
                new ItemLoanHistoryResult(base.page(), base.history(), at, date));
        assertThat(response.purchaseDate()).isEqualTo(date);
        assertThat(response.soldAt()).isEqualTo(at);
        assertThat(response.entries()).isEmpty();
        assertThat(response.pagination().hasNext()).isFalse();
        var empty = ItemLoanHistoryResponse.from(base);
        assertThat(empty.purchaseDate()).isNull();
        assertThat(empty.soldAt()).isNull();
    }
    @Test
    void soldItemWithoutSaleTimestampOrLoansStillHasSaleHistory() throws Exception {
        var db = org.springframework.r2dbc.core.DatabaseClient.create(io.r2dbc.spi.ConnectionFactories.get(
                "r2dbc:h2:mem:///sold_history_" + java.util.UUID.randomUUID().toString().replace("-", "")
                        + "?options=DB_CLOSE_DELAY=-1"));
        db.sql("CREATE SCHEMA app_item").then().block();
        db.sql("CREATE TABLE app_item.items (id BIGINT, owner_id BIGINT, status VARCHAR(20), status_before_borrow VARCHAR(20), sold_at TIMESTAMP WITH TIME ZONE, updated_at TIMESTAMP WITH TIME ZONE, purchase_date DATE)").then().block();
        db.sql("INSERT INTO app_item.items VALUES (1, 7, 'sold', NULL, NULL, TIMESTAMP WITH TIME ZONE '2026-12-29 00:00:00+00', NULL)").then().block();
        var ids = new onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration().externalIdCodec(
                java.util.Base64.getEncoder().encodeToString(new byte[64]));
        var reader = new R2dbcItemHistoryReader(db, ids, (item, owner, page) -> reactor.core.publisher.Mono.just(List.of()));
        var service = new ItemLoanHistoryService(reader, () -> reactor.core.publisher.Mono.just(
                new onon1101.lendingsystem.application.currentuser.CurrentUserContext(7, "user", "user", "u@example.com", "active")));
        var result = service.list(ids.encode(onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource.ITEM, 1), new PageSpec(0, 10)).block();
        assertThat(result.isSuccess()).isTrue();
        ItemLoanHistoryResponse response = result.match(ItemLoanHistoryResponse::from, code -> { throw new AssertionError(code); });
        assertThat(response.entries()).isEmpty();
        assertThat(response.soldAt()).isEqualTo(Instant.parse("2026-12-29T00:00:00Z"));
        assertThat(reader.findSoldAt(ids.encode(onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource.ITEM, 1), 8).block()).isNull();
    }

    @Test
    void anonymousViewerCanReadOnlyPublicItemHistory() throws Exception {
        var db = org.springframework.r2dbc.core.DatabaseClient.create(io.r2dbc.spi.ConnectionFactories.get(
                "r2dbc:h2:mem:///public_history_" + java.util.UUID.randomUUID().toString().replace("-", "")
                        + "?options=DB_CLOSE_DELAY=-1"));
        db.sql("CREATE SCHEMA app_item").then().block();
        db.sql("CREATE TABLE app_item.items (id BIGINT, owner_id BIGINT, status VARCHAR(20), status_before_borrow VARCHAR(20), sold_at TIMESTAMP WITH TIME ZONE, updated_at TIMESTAMP WITH TIME ZONE, purchase_date DATE)").then().block();
        db.sql("""
                INSERT INTO app_item.items (id, owner_id, status, status_before_borrow, purchase_date)
                VALUES (1, 7, 'available', NULL, DATE '2026-11-28'),
                       (2, 7, 'borrowed', 'available', NULL),
                       (3, 7, 'private', NULL, NULL),
                       (4, 7, 'archived', NULL, NULL),
                       (5, 7, 'sold', NULL, NULL),
                       (6, 7, 'borrowed', 'private', NULL)
                """).then().block();
        var ids = new onon1101.lendingsystem.infrastructure.security.ExternalIdConfiguration().externalIdCodec(
                java.util.Base64.getEncoder().encodeToString(new byte[64]));
        var reader = new R2dbcItemHistoryReader(db, ids, (item, owner, page) -> {
            assertThat(owner).isEqualTo(7L);
            return reactor.core.publisher.Mono.just(List.of());
        });
        var service = new ItemLoanHistoryService(reader, () -> reactor.core.publisher.Mono.error(
                new org.springframework.security.authentication.AuthenticationCredentialsNotFoundException("No token")));
        var page = new PageSpec(0, 10);
        for (long id : new long[] {1, 2, 3, 4, 5, 6, 99}) {
            var itemId = ids.encode(onon1101.lendingsystem.infrastructure.security.ExternalIdCodec.Resource.ITEM, id);
            var result = service.list(itemId, page).block();
            assertThat(result.isSuccess()).as("anonymous access to item %s", id).isEqualTo(id <= 2);
            if (id == 1) {
                ItemLoanHistoryResponse response = result.match(ItemLoanHistoryResponse::from,
                        code -> { throw new AssertionError(code); });
                assertThat(response.purchaseDate()).isEqualTo(LocalDate.of(2026, 11, 28));
            }
        }
    }

    @Test
    void invalidCredentialsAreNotTreatedAsAnonymous() {
        var error = new org.springframework.security.authentication.BadCredentialsException("Invalid token");
        var service = new ItemLoanHistoryService(null, () -> reactor.core.publisher.Mono.error(error));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.list("item", new PageSpec(0, 10)).block())
                .isSameAs(error);
    }

}
