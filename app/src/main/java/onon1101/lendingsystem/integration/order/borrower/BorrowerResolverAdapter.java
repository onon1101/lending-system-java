package onon1101.lendingsystem.integration.order.borrower;

import onon1101.lendingsystem.borrower.resolve.ResolveBorrowerUseCase;
import onon1101.lendingsystem.order.borrow.port.BorrowerReference;
import onon1101.lendingsystem.order.borrow.port.BorrowerResolver;

import onon1101.lendingsystem.order.domain.BorrowerUserId;
import onon1101.lendingsystem.order.domain.LenderId;

import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

@Component
public class BorrowerResolverAdapter implements BorrowerResolver {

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
