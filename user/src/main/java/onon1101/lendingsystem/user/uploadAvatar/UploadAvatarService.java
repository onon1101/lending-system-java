package onon1101.lendingsystem.user.uploadAvatar;

import java.time.Instant;
import java.util.Optional;

import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.application.currentuser.CurrentUserProvider;
import onon1101.lendingsystem.infrastructure.image.ImageConversionException;
import onon1101.lendingsystem.infrastructure.image.ImageConverter;
import onon1101.lendingsystem.infrastructure.image.ImageStorage;
import onon1101.lendingsystem.infrastructure.image.ImageValidationException;
import onon1101.lendingsystem.shared.domain.Result;
import onon1101.lendingsystem.user.uploadAvatar.error.UploadAvatarDomainError;
import onon1101.lendingsystem.user.uploadAvatar.repository.UploadAvatarReader;
import onon1101.lendingsystem.user.uploadAvatar.repository.UploadAvatarWriter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
@ConditionalOnProperty(
        prefix = "lending.rustfs",
        name = "enabled",
        havingValue = "true")
public class UploadAvatarService
        implements UploadAvatarUseCase {

    private static final Logger log =
            LoggerFactory.getLogger(UploadAvatarService.class);

    private static final int AVATAR_SIZE = 512;
    private static final int WEBP_QUALITY = 85;

    private final CurrentUserProvider currentUserProvider;
    private final UploadAvatarReader reader;
    private final UploadAvatarWriter writer;
    private final ImageConverter converter;
    private final ImageStorage storage;

    public UploadAvatarService(
            CurrentUserProvider currentUserProvider,
            UploadAvatarReader reader,
            UploadAvatarWriter writer,
            ImageConverter converter,
            ImageStorage storage) {

        this.currentUserProvider = currentUserProvider;
        this.reader = reader;
        this.writer = writer;
        this.converter = converter;
        this.storage = storage;
    }

    @Override
    public Mono<Result<UploadAvatarResult>> uploadAvatar(
            UploadAvatarCommand command) {

        return currentUserProvider
                .getCurrentUser()

                .flatMap(user ->
                        uploadForUser(user, command))

                .onErrorResume(
                        ImageValidationException.class,
                        this::validationFailure)

                .onErrorResume(
                        ImageConversionException.class,
                        this::conversionFailure);
    }

    private Mono<Result<UploadAvatarResult>> uploadForUser(
            CurrentUserContext user,
            UploadAvatarCommand command) {

        return reader
                .findAvatarObjectKey(user.privateUserId())

                .flatMap(oldKey ->
                        convertAndUpload(
                                user,
                                oldKey,
                                command))

                .switchIfEmpty(
                        Mono.just(
                                Result.failure(
                                        UploadAvatarDomainError
                                                .USER_NOT_FOUND)));
    }

    private Mono<Result<UploadAvatarResult>> convertAndUpload(
            CurrentUserContext user,
            Optional<String> oldKey,
            UploadAvatarCommand command) {

        return command.image()

                .flatMap(image ->
                        converter.toSquareWebp(
                                image,
                                AVATAR_SIZE,
                                WEBP_QUALITY))

                .flatMap(webp ->
                        storage.uploadAvatar(
                                user.publicUserId(),
                                webp))

                .flatMap(newKey ->
                        replaceAvatar(
                                user,
                                oldKey,
                                newKey));
    }

    private Mono<Result<UploadAvatarResult>> replaceAvatar(
            CurrentUserContext user,
            Optional<String> oldKey,
            String newKey) {

        return writer
                .replace(
                        user.privateUserId(),
                        oldKey,
                        newKey,
                        Instant.now())

                .doOnError(exception ->
                        log.error(
                                "Avatar database update failed. "
                                        + "Object requires reconciliation. "
                                        + "userId={}, key={}",
                                user.privateUserId(),
                                newKey,
                                exception))

                .flatMap(updated -> {

                    if (!updated) {
                        return handleConflict(newKey);
                    }

                    return handleSuccess(
                            user,
                            oldKey,
                            newKey);
                });
    }

    private Mono<Result<UploadAvatarResult>> handleSuccess(
            CurrentUserContext user,
            Optional<String> oldKey,
            String newKey) {

        return deletePreviousAvatar(
                user.publicUserId(),
                oldKey,
                newKey)

                .then(storage.previewUrl(newKey))

                .map(url ->
                        Result.<UploadAvatarResult>success(
                                new UploadAvatarResult(url)));
    }

    private Mono<Result<UploadAvatarResult>> handleConflict(
            String newKey) {

        return deleteQuietly(newKey)

                .thenReturn(
                        Result.<UploadAvatarResult>failure(
                                UploadAvatarDomainError
                                        .UPDATE_CONFLICT));
    }

    private Mono<Void> deletePreviousAvatar(
            String publicUserId,
            Optional<String> oldKey,
            String newKey) {

        String prefix = "avatars/" + publicUserId + "/";

        return Mono.justOrEmpty(oldKey)

                .filter(key -> !key.equals(newKey))

                .filter(key -> key.startsWith(prefix))

                .flatMap(this::deleteQuietly);
    }

    private Mono<Void> deleteQuietly(String key) {

        return storage
                .delete(key)

                .onErrorResume(exception -> {

                    log.warn(
                            "Failed to delete avatar object. key={}",
                            key,
                            exception);

                    return Mono.empty();
                });
    }

    private Mono<Result<UploadAvatarResult>> validationFailure(
            ImageValidationException exception) {

        var error = switch (exception.errorCode()) {

            case "Item.CoverTooLarge",
                 "Image.TooLarge" ->
                    UploadAvatarDomainError.TOO_LARGE;

            default ->
                    UploadAvatarDomainError.INVALID_IMAGE;
        };

        return Mono.just(Result.failure(error));
    }

    private Mono<Result<UploadAvatarResult>> conversionFailure(
            ImageConversionException exception) {

        log.error(
                "Avatar conversion failed",
                exception);

        return Mono.just(
                Result.failure(
                        UploadAvatarDomainError
                                .CONVERSION_FAILED));
    }
}
