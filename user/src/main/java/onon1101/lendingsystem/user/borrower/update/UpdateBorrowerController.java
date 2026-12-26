package onon1101.lendingsystem.user.borrower.update;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import onon1101.lendingsystem.web.response.ApiResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@Tag(name = "borrower", description = "借閱者管理 API")
@Validated
@RestController
@RequestMapping("/api/v1/borrowers/update")
public class UpdateBorrowerController {

    private final UpdateBorrowerService service;

    public UpdateBorrowerController(UpdateBorrowerService service) {
        this.service = service;
    }

    @Operation(summary = "修改借閱者顯示名稱")
    @PostMapping
    public Mono<ResponseEntity<ApiResponse<UpdateBorrowerResponse>>> update(
            @RequestHeader("Idempotency-Key")
            @NotBlank
            @Size(max = 128)
            @Pattern(regexp = "^[A-Za-z0-9._:-]+$")
            String idempotencyKey,

            @Valid
            @RequestBody
            UpdateBorrowerRequest request
    ) {
        UpdateBorrowerCommand command =
                new UpdateBorrowerCommand(
                        idempotencyKey,
                        request.borrowerId(),
                        request.displayName()
                );

        return service
                .update(command)
                .map(UpdateBorrowerResponse::from)
                .map(response ->
                        ResponseEntity.ok(
                                ApiResponse.success(HttpStatus.OK, response)
                        ));
    }
}
