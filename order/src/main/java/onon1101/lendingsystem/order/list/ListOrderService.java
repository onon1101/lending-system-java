package onon1101.lendingsystem.order.list;

import onon1101.lendingsystem.application.authorization.PermissionChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

@Service
public class ListOrderService implements ListOrderUseCase {

    private final ListOrderReader orderReader;
    private final PermissionChecker permissionChecker;

    public ListOrderService(ListOrderReader orderReader, PermissionChecker permissionChecker) {
        this.orderReader = orderReader;
        this.permissionChecker = permissionChecker;
    }

    @Transactional(readOnly = true)
    @Override
    public Mono<ListOrderResult> list(ListOrderQuery query) {

        return permissionChecker
                .require("order:read:related")
                .flatMapMany(user -> orderReader.findForUser(user.privateUserId(), query))
                .collectList()
                .map(order -> ListOrderResult.from(order, query));
    }
}
