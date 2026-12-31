package onon1101.lendingsystem.item.sell;

import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.shared.domain.DomainError;
import onon1101.lendingsystem.shared.domain.Result;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class SellItemService {
    private final PermissionChecker permissions;
    private final ExternalIdCodec ids;
    private final DatabaseClient db;

    public SellItemService(PermissionChecker permissions, ExternalIdCodec ids, DatabaseClient db) {
        this.permissions = permissions;
        this.ids = ids;
        this.db = db;
    }

    @Transactional
    @AuditedOperation(value = "item_sold", targetArgument = 0)
    public Mono<Result<String>> sell(String itemId) {
        return permissions
                .require("item:update:own")
                .flatMap(
                        user ->
                                db.sql(
                                                """
                UPDATE app_item.items SET status = 'sold', status_before_borrow = NULL,
                    sold_at = COALESCE(sold_at, CURRENT_TIMESTAMP),
                    updated_at = GREATEST(updated_at, CURRENT_TIMESTAMP)
                WHERE id = :id AND owner_id = :owner
                """)
                                        .bind(
                                                "id",
                                                ids.decode(ExternalIdCodec.Resource.ITEM, itemId))
                                        .bind("owner", user.privateUserId())
                                        .fetch()
                                        .rowsUpdated()
                                        .map(
                                                rows ->
                                                        rows == 1L
                                                                ? Result.success(itemId)
                                                                : Result.failure(new NotFound())));
    }

    private static final class NotFound extends DomainError {
        private NotFound() {
            super("Item.NotFound", "The item does not exist.");
        }
    }
}
