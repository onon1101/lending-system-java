package onon1101.lendingsystem.user.borrower.create;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "新增借閱者請求")
public record CreateBorrowerRequest(

        @Schema(
                description = "借閱者顯示名稱",
                example = "隔壁王叔叔",
                maxLength = 100
        )
        String displayName
) {
}
