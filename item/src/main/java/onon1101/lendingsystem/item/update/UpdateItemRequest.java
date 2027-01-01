package onon1101.lendingsystem.item.update;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import onon1101.lendingsystem.item.domain.ItemDetails;

@Schema(description = "完整更新物品資訊")
public record UpdateItemRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 2000) String description,
        @Schema(
                        description = "買取幣別，須與買取價格一起填寫或清除",
                        allowableValues = {"USD", "JPY", "TWD", "CNY"})
                String purchaseCurrency,
        @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal purchasePrice,
        @NotNull @Min(1) Integer quantity,
        @NotNull Boolean isAdult,
        @Size(max = 255) String material,
        @Size(max = 255) String author,
        @Size(max = 255) String circle,
        @Schema(description = "購買日期，留空表示未填寫", example = "2026-11-28") LocalDate purchaseDate,
        @Schema(
                        description = "可用性；省略或 null 保留原狀態，僅可在可用與不可用之間切換",
                        allowableValues = {"AVAILABLE", "UNAVAILABLE"},
                        example = "AVAILABLE")
                UpdateItemAvailability availability) {

    public ItemDetails toDetails() {
        return new ItemDetails(
                purchaseCurrency,
                purchasePrice,
                quantity,
                isAdult,
                material,
                author,
                circle,
                purchaseDate);
    }
}
