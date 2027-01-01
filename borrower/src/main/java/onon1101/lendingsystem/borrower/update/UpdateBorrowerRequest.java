package onon1101.lendingsystem.borrower.update;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "修改借閱者請求")
public record UpdateBorrowerRequest(
        @Schema(description = "新的借閱者顯示名稱", example = "前同事小明", maxLength = 100)
                @NotBlank @Size(max = 100) String displayName) {}
