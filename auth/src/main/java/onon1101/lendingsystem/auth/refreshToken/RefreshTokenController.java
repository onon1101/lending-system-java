package onon1101.lendingsystem.auth.refreshToken;

import io.swagger.v3.oas.annotations.Operation;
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
public class RefreshTokenController {

    private final RefreshTokenUseCase refreshTokenService;

    public RefreshTokenController(RefreshTokenUseCase refreshTokenService) {
        this.refreshTokenService = refreshTokenService;
    }

    @Operation(
            summary = "更新 Access Token",
            description =
                    "使用 refresh token 取得新的 access token 與 refresh token。"
                            + "舊 refresh token 在使用後立即失效。"
                            + "Refresh Token 無效時回傳 HTTP 401。")
    @PublicApi
    @PostMapping("/refresh")
    public Mono<ResponseEntity<ApiResponse<RefreshTokenResponse>>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        return refreshTokenService
                .refresh(new RefreshTokenCommand(request.refreshToken()))
                .map(
                        outcome ->
                                outcome.match(
                                        result -> {
                                            RefreshTokenResponse response =
                                                    new RefreshTokenResponse(
                                                            result.accessToken(),
                                                            "Bearer",
                                                            result.accessTokenExpiresIn(),
                                                            result.refreshToken(),
                                                            result.refreshTokenExpiresIn());

                                            return ResponseEntity.ok(
                                                    ApiResponse.success(HttpStatus.OK, response));
                                        },
                                        errorCode ->
                                                ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                                        .body(
                                                                ApiResponse.failure(
                                                                        HttpStatus.UNAUTHORIZED,
                                                                        errorCode))));
    }
}
