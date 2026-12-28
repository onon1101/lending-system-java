package onon1101.lendingsystem.order.manual.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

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

@Tag(
        name = "order",
        description = "借閱紀錄相關 API"
)
@RestController
@RequestMapping("/api/v1/orders")
public class CreateManualLoanController {

    private final CreateManualLoanUseCase useCase;

    private final CreateManualLoanWebMapper mapper;

    public CreateManualLoanController(
            CreateManualLoanUseCase useCase,
            CreateManualLoanWebMapper mapper
    ) {
        this.useCase = useCase;
        this.mapper = mapper;
    }

    // ========================================================
    // POST /api/v1/orders/manual
    // ========================================================

    @Operation(
            summary = "建立手動借閱紀錄",
            description = """
                    由物品擁有者指定借閱者並建立借閱紀錄。
                    支援尚未註冊的借閱者，以及補登過去的借閱時間。
                    建立成功後直接進入 borrowed 狀態。
                    """
    )
    @PostMapping(
            value = "/manual",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Mono<ResponseEntity<ApiResponse<CreateManualLoanResponse>>> create(
            @Valid
            @RequestBody
            CreateManualLoanRequest request
    ) {
        return Mono.fromSupplier(() ->
                        mapper.toCommand(request)
                )
                .flatMap(useCase::execute)
                .map(result ->
                        result.match(
                                this::success,
                                this::failure
                        )
                );
    }

    // ========================================================
    // Success
    // ========================================================

    private ResponseEntity<ApiResponse<CreateManualLoanResponse>> success(
            CreateManualLoanResult result
    ) {
        CreateManualLoanResponse response =
                mapper.toResponse(result);

        HttpStatus status = HttpStatus.CREATED;

        return ResponseEntity
                .status(status)
                .body(
                        ApiResponse.success(
                                status,
                                response
                        )
                );
    }

    // ========================================================
    // Failure
    // ========================================================

    private ResponseEntity<ApiResponse<CreateManualLoanResponse>> failure(
            String errorCode
    ) {
        HttpStatus status =
                CreateManualLoanErrorMapper.statusFor(
                        errorCode
                );

        return ResponseEntity
                .status(status)
                .body(
                        ApiResponse.failure(
                                status,
                                errorCode
                        )
                );
    }
}
