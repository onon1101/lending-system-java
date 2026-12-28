package onon1101.lendingsystem.borrower.resolve;

import reactor.core.publisher.Mono;

/**
 * 取得或建立已關聯系統帳號的借閱者。
 */
@org.springframework.modulith.NamedInterface("input")
public interface ResolveBorrowerUseCase {

    Mono<ResolveBorrowerResult> execute(
            ResolveBorrowerCommand command
    );
}
