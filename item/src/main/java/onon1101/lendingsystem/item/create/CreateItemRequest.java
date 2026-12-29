package onon1101.lendingsystem.item.create;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import onon1101.lendingsystem.item.domain.ItemDetails;

@Schema(description = "建立物品請求")
public record CreateItemRequest(
        @NotBlank @Size(max = 100)
        String name,
        @Size(max = 2000)
        String description,
        @Schema(description = "買取幣別，須與買取價格一起填寫或清除",
                allowableValues = {"USD", "JPY", "TWD", "CNY"})
        String purchaseCurrency,
        @DecimalMin("0.00") @Digits(integer = 8, fraction = 2)
        BigDecimal purchasePrice,
        @Schema(description = "持有數量，未填預設為 1")
        @Min(1)
        Integer quantity,
        @Schema(description = "是否為成人物品，未填預設為 false")
        Boolean isAdult,
        @Size(max = 255)
        String material,
        @Size(max = 255)
        String author,
        @Size(max = 255)
        String circle,
        @Schema(description = "購買日期，留空表示未填寫", example = "2026-11-28")
        LocalDate purchaseDate) {

    public ItemDetails toDetails() {
        return new ItemDetails(
                purchaseCurrency,
                purchasePrice,
                quantity == null ? 1 : quantity,
                Boolean.TRUE.equals(isAdult),
                material,
                author,
                circle,
                purchaseDate);
    }
}
