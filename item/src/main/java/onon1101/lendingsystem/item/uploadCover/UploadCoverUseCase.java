package onon1101.lendingsystem.item.uploadCover;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface UploadCoverUseCase {
    Mono<Result<UploadCoverResult>> uploadCover(UploadCoverCommand command);
}
