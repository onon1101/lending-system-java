package onon1101.lendingsystem.borrower.update;

import reactor.core.publisher.Mono;

public interface UpdateBorrowerUseCase {
    Mono<UpdateBorrowerResult> update(
            UpdateBorrowerCommand command
    );
}
