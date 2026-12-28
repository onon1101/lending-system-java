package onon1101.lendingsystem.borrower.list;

import onon1101.lendingsystem.borrower.domain.OwnerId;

import onon1101.lendingsystem.application.authorization.PermissionChecker;

import onon1101.lendingsystem.shared.pagination.Slice;

import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

@Service
public class ListBorrowersService implements ListBorrowersUseCase {

    private final ListBorrowersReader reader;
    private final PermissionChecker permissionChecker;

    public ListBorrowersService(
            ListBorrowersReader reader,
            PermissionChecker permissionChecker
    ) {
        this.reader = reader;
        this.permissionChecker = permissionChecker;
    }

    @Override
    public Mono<ListBorrowersResult> list(
            ListBorrowersQuery query
    ) {
        return permissionChecker
                .require("borrower:read:own")
                .flatMapMany(currentUser ->
                        reader.findByOwner(
                                OwnerId.of(currentUser.privateUserId()), query)
                )
                .collectList()
                .map(borrowers -> Slice.from(borrowers, query.pagination()))
                .map(slice -> new ListBorrowersResult(slice.items(), query
                        .pagination()
                        .page(), query
                        .pagination()
                        .size(), slice.hasNext()));
    }
}
