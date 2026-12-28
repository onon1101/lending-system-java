package onon1101.lendingsystem.borrower.lookup;

import org.springframework.stereotype.Service;

import reactor.core.publisher.Mono;

import java.util.Objects;

@Service
public class LookupBorrowerService implements LookupBorrowerUseCase{

    private final LookupBorrowerReader reader;

    public LookupBorrowerService(LookupBorrowerReader reader) {
        this.reader = reader;
    }

    @Override
    public Mono<LookupBorrowerResult> execute(
            LookupBorrowerQuery query
    ) {
        Objects.requireNonNull(
                query,
                "Lookup borrower query must not be null."
        );

        return reader.findByOwnerAndId(
                query.ownerId(),
                query.borrowerId()
        );
    }
}
