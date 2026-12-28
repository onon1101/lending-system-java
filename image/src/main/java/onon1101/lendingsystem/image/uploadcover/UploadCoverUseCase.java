package onon1101.lendingsystem.image.uploadcover;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface UploadCoverUseCase {
    Mono<Result<UploadCoverResult>> uploadCover(UploadCoverCommand command);
}
