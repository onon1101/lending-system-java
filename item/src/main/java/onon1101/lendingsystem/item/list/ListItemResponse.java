package onon1101.lendingsystem.item.list;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import onon1101.lendingsystem.web.pagination.PaginationResponse;

public record ListItemResponse(List<ItemResponse> items, PaginationResponse response) {

    public ListItemResponse {
        items = List.copyOf(items);
    }

    public static ListItemResponse from(ListItemsResult result) {
        var items =
                result.items().stream()
                        .map(preview -> ItemResponse.from(preview.item(), preview.imageUrl()))
                        .toList();
        return new ListItemResponse(
                items, new PaginationResponse(result.page(), result.size(), result.hasNext()));
    }

    public record ItemResponse(
            String itemId,
            String ownerId,
            String ownerUsername,
            String name,
            String description,
            ItemAvailability availability,
            boolean ownedByCurrentUser,
            boolean canRequestBorrow,
            Instant createdAt,
            Instant updatedAt,
            String imageUrl,
            String purchaseCurrency,
            BigDecimal purchasePrice,
            String author,
            boolean isAdult) {

        public static ItemResponse from(ListedItem item) {
            return from(item, null);
        }

        public static ItemResponse from(ListedItem item, String imageUrl) {
            return new ItemResponse(
                    item.itemId(),
                    item.ownerId(),
                    item.ownerUsername(),
                    item.name(),
                    item.description(),
                    item.availability(),
                    item.ownedByViewer(),
                    item.canRequestBorrow(),
                    item.createdAt(),
                    item.updatedAt(),
                    imageUrl,
                    item.purchaseCurrency(),
                    item.purchasePrice(),
                    item.author(),
                    item.isAdult());
        }
    }
}
