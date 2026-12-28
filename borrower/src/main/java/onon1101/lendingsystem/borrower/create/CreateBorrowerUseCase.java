package onon1101.lendingsystem.borrower.create;

import reactor.core.publisher.Mono;

public interface CreateBorrowerUseCase {
    Mono<CreateBorrowerResult> create(
            CreateBorrowerCommand command
    );
}
