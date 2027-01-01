package onon1101.lendingsystem.auth.login;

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

@Tag(name = "auth", description = "認證相關 API")
@RestController
@RequestMapping("/api/v1/auth")
public class LoginController {

    private final LoginUseCase loginService;

    public LoginController(LoginUseCase loginService) {
        this.loginService = loginService;
    }

    @Operation(summary = "登入", description = "使用帳號與密碼登入；認證失敗回傳 401，嘗試次數過多回傳 429。")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "429",
                description = "請求遭拒絕",
                content = @Content(schema = @Schema(implementation = ApiResponse.class))),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401",
                description = "請求遭拒絕",
                content = @Content(schema = @Schema(implementation = ApiResponse.class))),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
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
    @PostMapping("/login")
    public Mono<ResponseEntity<ApiResponse<LoginResponse>>> login(
            @Valid @RequestBody LoginRequest request) {
        return loginService
                .login(new LoginCommand(request.username(), request.password()))
                .map(
                        outcome ->
                                outcome.match(
                                        result -> {
                                            LoginResponse data =
                                                    new LoginResponse(
                                                            result.accessToken(),
                                                            "Bearer",
                                                            result.accessTokenExpiresIn(),
                                                            result.refreshToken(),
                                                            result.refreshTokenExpiresIn());
                                            return ResponseEntity.ok(
                                                    ApiResponse.success(HttpStatus.OK, data));
                                        },
                                        errorCode -> {
                                            HttpStatus status =
                                                    errorCode.equals("Auth.TooManyAttempts")
                                                            ? HttpStatus.TOO_MANY_REQUESTS
                                                            : HttpStatus.UNAUTHORIZED;
                                            return ResponseEntity.status(status)
                                                    .body(ApiResponse.failure(status, errorCode));
                                        }));
    }
}
