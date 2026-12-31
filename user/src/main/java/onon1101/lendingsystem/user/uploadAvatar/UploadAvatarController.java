package onon1101.lendingsystem.user.uploadAvatar;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import onon1101.lendingsystem.infrastructure.image.ImageReader;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.web.response.ApiResponse;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@Tag(
        name = "user",
        description = "使用者服務相關 API")
@RestController
@RequestMapping("/api/v1/user")
@ConditionalOnProperty(
        prefix = "lending.rustfs",
        name = "enabled",
        havingValue = "true")
public class UploadAvatarController {

    private final UploadAvatarUseCase service;
    private final ImageReader reader;

    public UploadAvatarController(
            UploadAvatarUseCase service,
            ImageReader reader) {

        this.service = service;
        this.reader = reader;
    }

    @Operation(
            summary = "上傳使用者頭像",
            description = """
                    上傳使用者頭像。
                    支援 JPEG、PNG、WebP，最大 5 MB。
                    上傳後自動轉換為 512 × 512 WebP。
                    """)
    @PutMapping(
            value = "/avatar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<ApiResponse<UploadAvatarResponse>>>
    uploadAvatar(
            @RequestPart("file") FilePart file) {

        var command = new UploadAvatarCommand(
                reader.read(file));

        return service
                .uploadAvatar(command)
                .map(this::toResponse);
    }

    private ResponseEntity<ApiResponse<UploadAvatarResponse>>
    toResponse(Result<UploadAvatarResult> outcome) {

        return outcome.match(
                result -> {

                    var response =
                            UploadAvatarResponse.from(result);

                    var body = ApiResponse.success(
                            HttpStatus.OK,
                            response);

                    return ResponseEntity.ok(body);
                },
                this::failure);
    }

    private ResponseEntity<ApiResponse<UploadAvatarResponse>>
    failure(String errorCode) {

        HttpStatus status = switch (errorCode) {

            case "User.NotFound" ->
                    HttpStatus.NOT_FOUND;

            case "User.InvalidAvatar" ->
                    HttpStatus.BAD_REQUEST;

            case "User.AvatarTooLarge" ->
                    HttpStatus.PAYLOAD_TOO_LARGE;

            case "User.AvatarUpdateConflict" ->
                    HttpStatus.CONFLICT;

            case "User.AvatarConversionFailed" ->
                    HttpStatus.SERVICE_UNAVAILABLE;

            default ->
                    HttpStatus.INTERNAL_SERVER_ERROR;
        };

        return ResponseEntity.status(status)
                .body(ApiResponse.failure(status, errorCode));
    }
}
