package onon1101.lendingsystem.user.borrower.list;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "借閱者名單")
public record ListBorrowersResponse(

        @Schema(description = "借閱者列表")
        List<BorrowerResponse> borrowers,

        @Schema(description = "目標頁碼")
        int page,

        @Schema(description = "每頁筆數")
        int size,

        @Schema(description = "是否有下一頁")
        boolean hasNext
) {

    public static ListBorrowersResponse from(
            ListBorrowersResult result
    ) {
        return new ListBorrowersResponse(
                result.borrowers()
                        .stream()
                        .map(BorrowerResponse::from)
                        .toList(),
                result.page(),
                result.size(),
                result.hasNext()
        );
    }

    @Schema(description = "借閱者資料")
    public record BorrowerResponse(

            @Schema(description = "借閱者識別碼")
            String borrowerId,

            @Schema(description = "借閱者名稱")
            String displayName,

            @Schema(description = "是否已關聯系統帳號")
            boolean linked,

            @Schema(description = "建立時間")
            Instant createdAt,

            @Schema(description = "更新時間")
            Instant updatedAt
    ) {
        public static BorrowerResponse from(
                ListedBorrower borrower
        ) {
            return new BorrowerResponse(
                    borrower.borrowerId(),
                    borrower.displayName(),
                    borrower.linked(),
                    borrower.createdAt(),
                    borrower.updatedAt()
            );
        }
    }
}
