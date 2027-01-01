package onon1101.lendingsystem.user.register;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import onon1101.lendingsystem.web.response.ApiResponse;
import onon1101.lendingsystem.web.security.PublicApi;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Tag(name = "user", description = "使用者服務相關 API")
@RestController
@RequestMapping("/api/v1/users")
public class RegisterController {

    private final RegisterUseCase registerService;

    public RegisterController(RegisterUseCase registerService) {
        this.registerService = registerService;
    }

    @Operation(
            summary = "註冊使用者",
            description =
                    "建立帳號並寄送 Email 驗證信。業務失敗時 errorCode 可能為 User.InvalidEmail 或"
                            + " User.InvalidRegistration。")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "409",
                description = "請求遭拒絕",
                content = @Content(schema = @Schema(implementation = ApiResponse.class))),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "201",
                description = "操作成功",
                useReturnTypeSchema = true),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400",
                description = "請求格式或欄位驗證失敗",
                content = @Content(schema = @Schema(implementation = ApiResponse.class))),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "500",
                description = "系統未預期錯誤",
                content = @Content(schema = @Schema(implementation = ApiResponse.class))),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "503",
                description = "資料庫暫時無法連線",
                content = @Content(schema = @Schema(implementation = ApiResponse.class)))
    })
    @PublicApi
    @PostMapping
    public Mono<ResponseEntity<ApiResponse<RegisterResponse>>> register(
            @Valid @RequestBody RegisterRequest request) {
        return registerService
                .register(
                        new RegisterCommand(
                                request.username(), request.password(), request.email()))
                .map(
                        outcome ->
                                outcome.match(
                                        result -> {
                                            RegisterResponse data =
                                                    new RegisterResponse(result.userId());
                                            return ResponseEntity.status(HttpStatus.CREATED)
                                                    .body(
                                                            ApiResponse.success(
                                                                    HttpStatus.CREATED, data));
                                        },
                                        errorCode -> {
                                            HttpStatus status =
                                                    errorCode.equals("User.RegistrationConflict")
                                                            ? HttpStatus.CONFLICT
                                                            : HttpStatus.BAD_REQUEST;
                                            return ResponseEntity.status(status)
                                                    .body(ApiResponse.failure(status, errorCode));
                                        }));
    }
}
