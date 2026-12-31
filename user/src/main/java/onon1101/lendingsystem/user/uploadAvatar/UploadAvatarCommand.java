package onon1101.lendingsystem.user.uploadAvatar;

import onon1101.lendingsystem.infrastructure.image.ValidatedImage;
import reactor.core.publisher.Mono;

import java.util.Objects;

public record UploadAvatarCommand(
        Mono<ValidatedImage> image
) {

    public UploadAvatarCommand {
        Objects.requireNonNull(image);
    }
}
