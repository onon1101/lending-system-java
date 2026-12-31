package onon1101.lendingsystem.user.whoami;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import onon1101.lendingsystem.infrastructure.image.ImageStorage;
import onon1101.lendingsystem.user.uploadAvatar.repository.UploadAvatarReader;
import onon1101.lendingsystem.web.response.ApiResponse;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@Tag(
        name = "user",
        description = "使用者服務相關 API")
@RestController
@RequestMapping("/api/v1/user")
public class WhoAmIController {

    private final CurrentUserProvider currentUserProvider;
    private final UploadAvatarReader avatarReader;
    private final ObjectProvider<ImageStorage> imageStorage;

    public WhoAmIController(
            CurrentUserProvider currentUserProvider,
            UploadAvatarReader avatarReader,
            ObjectProvider<ImageStorage> imageStorage) {

        this.currentUserProvider = currentUserProvider;
        this.avatarReader = avatarReader;
        this.imageStorage = imageStorage;
    }

    @Operation(
            summary = "取得目前登入使用者",
            description = "取得目前登入使用者資料與頭像網址")
    @GetMapping("/whoami")
    public Mono<ResponseEntity<ApiResponse<WhoAmIResponse>>>
    whoAmI() {

        return currentUserProvider
                .getCurrentUser()

                .flatMap(this::loadUser)

                .map(response ->
                        ResponseEntity.ok(
                                ApiResponse.success(
                                        HttpStatus.OK,
                                        response)));
    }

    private Mono<WhoAmIResponse> loadUser(
            CurrentUserContext user) {

        ImageStorage storage = imageStorage.getIfAvailable();

        if (storage == null) {
            return Mono.just(toResponse(user, null));
        }

        return avatarReader
                .findAvatarObjectKey(user.privateUserId())

                .flatMap(key -> Mono.justOrEmpty(key))

                .flatMap(storage::previewUrl)

                .map(url -> toResponse(user, url))

                .defaultIfEmpty(toResponse(user, null));
    }

    private WhoAmIResponse toResponse(
            CurrentUserContext user,
            String avatarUrl) {

        return new WhoAmIResponse(
                user.publicUserId(),
                user.username(),
                user.email(),
                user.status(),
                avatarUrl);
    }
}
