package onon1101.lendingsystem.application.idempotency;

import reactor.core.publisher.Mono;

public interface IdempotencyRepository {

    Mono<Boolean> tryAcquire(long actorId, String operation, String key, String requestHash);

    Mono<IdempotencyRecord> find(long actorId, String operation, String key);

    Mono<Void> complete(long actorId, String operation, String key, Object response);
}
