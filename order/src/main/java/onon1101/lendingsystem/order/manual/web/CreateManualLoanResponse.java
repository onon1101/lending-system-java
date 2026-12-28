package onon1101.lendingsystem.order.manual.web;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "手動借閱建立結果")
public record CreateManualLoanResponse(


        @Schema(description = "借閱紀錄外部識別碼")
        String orderId,

        @Schema(description = "物品外部識別碼")
        String itemId,

        @Schema(description = "借閱者外部識別碼")
        String borrowerId,

        @Schema(
                description = "借閱當下的借閱者名稱快照",
                example = "王小明"
        )
        String borrowerNameSnapshot,

        @Schema(
                description = "登記時的物品名稱快照",
                example = "相機"
        )
        String itemNameSnapshot,

        @Schema(
                description = "借閱來源",
                example = "manual"
        )
        String source,

        @Schema(
                description = "借閱狀態",
                example = "returned"
        )
        String status,

        @Schema(
                description = "實際借閱時間",
                example = "2026-12-01T10:00:00Z"
        )
        Instant borrowedAt,

        @Schema(
                description = "實際歸還時間，尚未歸還時為 null",
                example = "2026-12-15T10:00:00Z"
        )
        Instant returnedAt,

        @Schema(
                description = "借閱紀錄建立時間",
                example = "2026-12-21T08:00:00Z"
        )
        Instant createdAt

) {
}
