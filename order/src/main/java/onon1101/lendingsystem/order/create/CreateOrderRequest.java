package onon1101.lendingsystem.order.create;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;

import jakarta.validation.constraints.NotNull;


@Schema(description = "建立借閱申請")
public record CreateOrderRequest(
        @NotBlank
        @Schema(description = "物品公開 ID")
        String itemId,
        @NotNull
        @Schema(description = "預計借閱日期，不得早於今天")
        LocalDate plannedBorrowDate,
        @NotNull
        @Schema(description = "預計歸還日期，須晚於借閱日期，且不得超過今天起算十年")
        LocalDate plannedReturnDate) {}
