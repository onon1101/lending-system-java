package onon1101.lendingsystem.borrower.lookup;

import reactor.core.publisher.Mono;

/**
 * 查詢指定擁有者名單中的借閱者。
 *
 * <p>當借閱者不存在，或不屬於指定擁有者時，
 * 回傳空的 Mono。</p>
 */
@org.springframework.modulith.NamedInterface("input")
public interface LookupBorrowerUseCase {

    Mono<LookupBorrowerResult> execute(
            LookupBorrowerQuery query
    );
}
