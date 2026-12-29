package onon1101.lendingsystem.item.retrieve;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import onon1101.lendingsystem.item.domain.ItemAvailability;
import java.math.BigDecimal;
import java.time.LocalDate;


@Schema(description = "物品詳細資訊")
public record RetrieveItemResponse(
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
        @Schema(description = "買取幣別", example = "JPY")
        String purchaseCurrency,
        @Schema(description = "單件買取價格", example = "1500.00")
        BigDecimal purchasePrice,
        @Schema(description = "持有數量", example = "1")
        int quantity,
        @Schema(description = "是否為成人物品", example = "false")
        boolean isAdult,
        @Schema(description = "材質", example = "壓克力")
        String material,
        @Schema(description = "作者")
        String author,
        @Schema(description = "社團")
        String circle,
        @Schema(description = "購買日期，留空表示未填寫", example = "2026-11-28")
        LocalDate purchaseDate) {

    public static RetrieveItemResponse from(RetrieveItemResult result) {
        return new RetrieveItemResponse(
                result.itemId(),
                result.ownerId(),
                result.ownerUsername(),
                result.name(),
                result.description(),
                result.availability(),
                result.ownedByCurrentUser(),
                result.canRequestBorrow(),
                result.createdAt(),
                result.updatedAt(),
                result.imageUrl(),
                result.purchaseCurrency(),
                result.purchasePrice(),
                result.quantity(),
                result.isAdult(),
                result.material(),
                result.author(),
                result.circle(),
                result.purchaseDate());
    }
}
