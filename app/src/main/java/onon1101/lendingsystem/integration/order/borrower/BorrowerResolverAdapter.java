package onon1101.lendingsystem.integration.order.borrower;
import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerUseCase;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;
import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;

import reactor.core.publisher.Mono;

@org.springframework.modulith.NamedInterface("adapters")
public final class BorrowerResolverAdapter implements BorrowerResolver {

    private final ResolveBorrowerUseCase resolveBorrower;

    public BorrowerResolverAdapter(
            ResolveBorrowerUseCase resolveBorrower
    ) {
        this.resolveBorrower = resolveBorrower;
    }

    @Override
    public Mono<BorrowerReference> resolve(
            LenderId lenderId,
            BorrowerUserId borrowerUserId
    ) {
        return resolveBorrower
                .execute(BorrowerMapper.toCommand(lenderId, borrowerUserId))
                .map(BorrowerMapper::toReference);
    }
}
