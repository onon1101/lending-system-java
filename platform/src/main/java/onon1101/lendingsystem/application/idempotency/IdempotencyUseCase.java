package onon1101.lendingsystem.application.idempotency;

import java.util.function.Supplier;
import reactor.core.publisher.Mono;

public interface IdempotencyUseCase {
    <T extends IdempotencyResult> Mono<T> execute(
            long actorId,
            String operation,
            String key,
            Object request,
            Class<T> responseType,
            Supplier<Mono<T>> action);
}
