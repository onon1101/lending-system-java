package onon1101.lendingsystem.integration.order.borrower;

import onon1101.lendingsystem.borrower.lookup.LookupBorrowerUseCase;
import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.manual.port.BorrowerReferenceReader;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * 將 Order Module 的借閱者查詢需求，
 * 轉接至 Borrower Module 的查詢接口。
 */
@org.springframework.modulith.NamedInterface("adapters")
public class BorrowerReferenceReaderAdapter implements BorrowerReferenceReader {

    private final LookupBorrowerUseCase lookupBorrower;

    public BorrowerReferenceReaderAdapter(
            LookupBorrowerUseCase lookupBorrower
    ) {
        this.lookupBorrower = Objects.requireNonNull(
                lookupBorrower
        );
    }

    @Override
    public Mono<BorrowerReference> findByLenderAndId(
            LenderId lenderId,
            BorrowerRefId borrowerRefId
    ) {
        return lookupBorrower
                .execute(ManualLoanBorrowerMapper.toQuery(
                        lenderId, borrowerRefId))
                .map(ManualLoanBorrowerMapper::toReference);
    }
}
