package onon1101.lendingsystem.order.manual.port;

import onon1101.lendingsystem.order.domain.BorrowedAt;
import onon1101.lendingsystem.order.domain.ReturnedAt;
import onon1101.lendingsystem.order.domain.ItemId;
import onon1101.lendingsystem.order.domain.LenderId;
import onon1101.lendingsystem.order.manual.ManualLoanConflict;
import onon1101.lendingsystem.order.manual.ManualLoanItem;
import reactor.core.publisher.Mono;

public interface ManualLoanReader {


    /**
     * 鎖定出借者擁有的物品。
     *
     * <p>必須在同一個資料庫交易中完成鎖定、
     * 衝突檢查以及借閱紀錄建立。</p>
     *
     * <p>物品不存在或不屬於指定出借者時，
     * 回傳 Mono.empty()。</p>
     */
    Mono<ManualLoanItem> lockOwnedItem(
            ItemId itemId,
            LenderId lenderId
    );

    /**
     * 檢查手動借閱是否與現有借閱紀錄衝突。
     *
     * <p>應在取得物品鎖之後執行。</p>
     */
    Mono<ManualLoanConflict> findConflict(
            ItemId itemId,
            BorrowedAt borrowedAt,
            ReturnedAt returnedAt
    );
}
