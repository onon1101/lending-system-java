package onon1101.lendingsystem.order.manual.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import onon1101.lendingsystem.order.manual.CreateManualLoanCommand;
import org.springframework.web.bind.annotation.RequestHeader;
import onon1101.lendingsystem.order.manual.CreateManualLoanResult;
import onon1101.lendingsystem.order.manual.CreateManualLoanUseCase;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Tag(name = "order", description = "借閱紀錄相關 API")
@RestController
@RequestMapping("/api/v1/orders")
public class CreateManualLoanController {
    private final CreateManualLoanUseCase useCase;
    private final CreateManualLoanWebMapper mapper;

    public CreateManualLoanController(CreateManualLoanUseCase useCase, CreateManualLoanWebMapper mapper) {
        this.useCase = useCase;
        this.mapper = mapper;
    }

    @Operation(
            summary = "手動建立借閱紀錄",
            description = """
                由物品擁有者手動建立借閱紀錄。
                支援尚未註冊的借閱者及補登歷史借閱紀錄。

                未提供 returnedAt 時，建立 borrowed 狀態。
                提供 returnedAt 時，建立 returned 狀態。

                指定 returnedAt 時必須同時提供 borrowedAt。
                借閱時間及歸還時間不得晚於現在。
                歸還時間不得早於借閱時間。
                """
    )
    @PostMapping(value = "/manual", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<ApiResponse<CreateManualLoanResponse>>> create(
            @Parameter(required = true, description = "每次新操作提供新鍵，重送時沿用相同鍵")
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateManualLoanRequest request) {
        if (!CreateManualLoanCommand.isValidIdempotencyKey(idempotencyKey)) {
            return Mono.just(ResponseEntity.badRequest()
                    .body(ApiResponse.failure(HttpStatus.BAD_REQUEST, "Idempotency.InvalidKey")));
        }
        return Mono.fromSupplier(() -> mapper.toCommand(idempotencyKey, request))
                .flatMap(useCase::execute)
                .map(result -> result.match(this::success, this::failure));
    }

    private ResponseEntity<ApiResponse<CreateManualLoanResponse>> success(CreateManualLoanResult result) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED, mapper.toResponse(result)));
    }

    private ResponseEntity<ApiResponse<CreateManualLoanResponse>> failure(String errorCode) {
        HttpStatus status = CreateManualLoanErrorMapper.statusFor(errorCode);
        return ResponseEntity.status(status).body(ApiResponse.failure(status, errorCode));
    }
}
