package onon1101.lendingsystem.borrower.resolve;

import onon1101.lendingsystem.borrower.domain.BorrowerDomainException;
import onon1101.lendingsystem.borrower.domain.LinkedUserId;
import onon1101.lendingsystem.borrower.domain.OwnerId;
import onon1101.lendingsystem.borrower.resolve.port.BorrowerAccountReader;

import onon1101.lendingsystem.shared.time.IClock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Mono;

@Service
public class ResolveBorrowerService implements ResolveBorrowerUseCase {

    private final ResolveBorrowerRepository repository;
    private final BorrowerAccountReader accountReader;
    private final IClock clock;

    public ResolveBorrowerService(ResolveBorrowerRepository repository,
                                  BorrowerAccountReader accountReader,
                                  IClock clock) {
        this.repository = repository;
        this.accountReader = accountReader;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Mono<ResolveBorrowerResult> execute(ResolveBorrowerCommand command) {
        return Mono.defer(() -> {
            OwnerId ownerId = command.ownerId();

            LinkedUserId linkedUserId = command.linkedUserId();

            validateParticipants(ownerId, linkedUserId);

            return repository
                    .findLinkedBorrower(ownerId, linkedUserId)
                    .switchIfEmpty(Mono.defer(
                            () -> createBorrower(ownerId, linkedUserId)));
        });
    }

    private Mono<ResolveBorrowerResult> createBorrower(
            OwnerId ownerId, LinkedUserId linkedUserId
    ) {
        return accountReader
                .findDefaultDisplayName(linkedUserId)
                .switchIfEmpty(
                        Mono.error(new IllegalStateException(
                                "Linked user does not exist."
                        ))
                )
                .flatMap(displayName ->
                        repository.createIfAbsent(
                                ownerId,
                                linkedUserId,
                                displayName,
                                clock.now()
                        ))
                .then(Mono.defer(() ->
                        repository.findLinkedBorrower(ownerId, linkedUserId)))
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "Unable to resolve borrower."
                )));
    }

    private void validateParticipants(
            OwnerId ownerId, LinkedUserId linkedUserId
    ) {
        if (ownerId.value() == linkedUserId.value()) {
            throw new BorrowerDomainException(
                    "Borrower must not be linked to the owner."
            );
        }
    }
}
