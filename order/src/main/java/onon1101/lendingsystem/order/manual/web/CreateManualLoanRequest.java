package onon1101.lendingsystem.order.manual.web;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Schema(description = "建立手動借閱紀錄")
public record CreateManualLoanRequest(

        @Schema(description = "物品的外部識別碼",
        requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 64)
        String itemId,

        @Schema(
                description = "借閱者的外部識別碼",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank
        @Size(max = 64)
        String borrowerId,

        @Schema(
                description = "實際借閱時間，未提供時使用目前時間",
                example = "2026-12-20T10:00:00Z",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Instant borrowedAt,

        @Schema(
                description = "出借者的手動借閱備注",
                example = "含電池及充電器",
                maxLength = 2000,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String note
) {
}
