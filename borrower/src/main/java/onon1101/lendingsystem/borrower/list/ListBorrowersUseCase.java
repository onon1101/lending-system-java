package onon1101.lendingsystem.borrower.list;

import reactor.core.publisher.Mono;

public interface ListBorrowersUseCase {
    Mono<ListBorrowersResult> list(
            ListBorrowersQuery query
    );
}
