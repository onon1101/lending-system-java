package onon1101.lendingsystem.user.uploadAvatar;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface UploadAvatarUseCase {

    Mono<Result<UploadAvatarResult>> uploadAvatar(
            UploadAvatarCommand command
    );
}
