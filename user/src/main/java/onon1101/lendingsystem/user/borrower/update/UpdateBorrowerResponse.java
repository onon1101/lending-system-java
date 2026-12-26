package onon1101.lendingsystem.user.borrower.update;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "修改借閱者回應")
public record UpdateBorrowerResponse(

        @Schema(description = "借閱者識別碼")
        String borrowerId,

        @Schema(description = "修改後顯示的名稱")
        String displayName
) {

    public static UpdateBorrowerResponse from(UpdateBorrowerResult result) {
        return new UpdateBorrowerResponse(
                result.borrowerId(),
                result.displayName()
        );
    }
}
