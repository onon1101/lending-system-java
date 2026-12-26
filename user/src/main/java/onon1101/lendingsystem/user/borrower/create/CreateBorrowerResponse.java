package onon1101.lendingsystem.user.borrower.create;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "新增借閱者回應")
public record CreateBorrowerResponse(

        @Schema(description = "借閱者識別碼")
        String borrowerId
) {

    public static CreateBorrowerResponse from(
            CreateBorrowerResult result
    ) {
        return new CreateBorrowerResponse(
                result.borrowerId()
        );
    }
}
