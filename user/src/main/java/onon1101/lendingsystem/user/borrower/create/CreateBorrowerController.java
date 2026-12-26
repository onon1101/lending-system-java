package onon1101.lendingsystem.user.borrower.create;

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

@Tag(
        name = "borrower",
        description = "借閱者管理 API"
)
@Validated
@RestController
@RequestMapping("/api/v1/borrowers/create")
public class CreateBorrowerController {

    private final CreateBorrowerService service;

    public CreateBorrowerController(CreateBorrowerService service) {
        this.service = service;
    }

    @Operation(summary = "新增借閱者")
    @PostMapping
    public Mono<ResponseEntity<ApiResponse<CreateBorrowerResponse>>> create(
            @RequestHeader("Idempotency-Key")
            @NotBlank
            @Size(max = 128)
            @Pattern(regexp = "^[A-Za-z0-9._:-]+$")
            String idempotencyKey,

            @Valid
            @RequestBody
            CreateBorrowerRequest request
    ) {
        CreateBorrowerCommand command =
                new CreateBorrowerCommand(
                        idempotencyKey,
                        request.displayName()
                );

        return service
                .create(command)
                .map(CreateBorrowerResponse::from)
                .map(response -> ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(ApiResponse.success(
                                HttpStatus.CREATED,
                                response
                        )));
    }
}
