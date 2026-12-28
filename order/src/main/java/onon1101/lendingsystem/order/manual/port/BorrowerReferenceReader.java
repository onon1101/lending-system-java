package onon1101.lendingsystem.order.manual.port;

import onon1101.lendingsystem.order.domain.BorrowerRefId;
import onon1101.lendingsystem.order.domain.BorrowerReference;
import onon1101.lendingsystem.order.domain.LenderId;
import reactor.core.publisher.Mono;

/**
 * 查詢出借者名單中的借閱者。
 *
 * <p>當借閱者不存在，或不屬於指定出借者時，
 * 回傳空的 Mono。</p>
 */
@org.springframework.modulith.NamedInterface("output")
public interface BorrowerReferenceReader {

    Mono<BorrowerReference> findByLenderAndId(
            LenderId lenderId,
            BorrowerRefId  borrowerRefId
    );
}
