package onon1101.lendingsystem.order.manual.port;

import onon1101.lendingsystem.order.domain.ManualLoan;
import reactor.core.publisher.Mono;

public interface ManualLoanWriter {

    /**
     * 建立手動借閱紀錄。
     *
     * @return 資料庫產生的借閱紀錄識別碼
     */
    Mono<Long> insert(ManualLoan loan);
}
