package onon1101.lendingsystem.item.sell;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import onon1101.lendingsystem.infrastructure.security.ExternalIdCodec;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import reactor.core.publisher.Mono;

@RestController
public class SellItemController {
    private final PermissionChecker permissions;
    private final ExternalIdCodec ids;
    private final DatabaseClient db;

    public SellItemController(PermissionChecker permissions, ExternalIdCodec ids, DatabaseClient db) {
        this.permissions = permissions;
        this.ids = ids;
        this.db = db;
    }

    @PostMapping("/api/v1/items/{itemId}/sell")
    public Mono<ResponseEntity<ApiResponse<Void>>> sell(@PathVariable String itemId) {
        return permissions.require("item:update:own").flatMap(user -> db.sql("""
                UPDATE app_item.items SET status = 'sold', status_before_borrow = NULL,
                    sold_at = COALESCE(sold_at, CURRENT_TIMESTAMP),
                    updated_at = GREATEST(updated_at, CURRENT_TIMESTAMP)
                WHERE id = :id AND owner_id = :owner
                """)
                .bind("id", ids.decode(ExternalIdCodec.Resource.ITEM, itemId))
                .bind("owner", user.privateUserId()).fetch().rowsUpdated()
                .map(rows -> rows == 1L
                        ? ResponseEntity.ok(ApiResponse.<Void>success(HttpStatus.OK, null))
                        : ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                                ApiResponse.<Void>failure(HttpStatus.NOT_FOUND, "Item.NotFound"))));
    }
}
