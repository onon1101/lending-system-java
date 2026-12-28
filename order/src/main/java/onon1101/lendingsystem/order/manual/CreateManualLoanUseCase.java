package onon1101.lendingsystem.order.manual;

import onon1101.lendingsystem.shared.domain.Result;
import reactor.core.publisher.Mono;

public interface CreateManualLoanUseCase {

    /**
     * 由目前登入的物品擁有者建立手動借閱紀錄。
     *
     * <p>允許指定已經存在於出借者名單中的借閱者，
     * 並允許補登過去的實際借閱時間。</p>
     *
     * <p>建立成功後，借閱紀錄直接進入 borrowed 狀態。</p>
     */
    Mono<Result<CreateManualLoanResult>> execute(
            CreateManualLoanCommand command
    );
}
