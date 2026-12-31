package onon1101.lendingsystem.application.audit;

import java.util.ArrayList;
import java.util.List;
import onon1101.lendingsystem.application.audit.attributes.AuditEventAttribute;
import onon1101.lendingsystem.shared.domain.Result;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.NoTransactionException;
import org.springframework.transaction.reactive.TransactionSynchronization;
import org.springframework.transaction.reactive.TransactionSynchronizationManager;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Signal;
import reactor.util.context.ContextView;

/** Handles Result, explicit business outcomes and Mono<Void>, including nested transactions. */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class OperationAuditAspect {
    private final ApplicationEventPublisher publisher;

    public OperationAuditAspect(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Around("@annotation(operation)")
    public Object audit(ProceedingJoinPoint invocation, AuditedOperation operation)
            throws Throwable {
        Object returned;
        try {
            returned = invocation.proceed();
        } catch (Throwable failure) {
            publish(
                    event(operation, List.of(), null, failure),
                    reactor.util.context.Context.empty());
            throw failure;
        }
        if (!(returned instanceof Mono<?> source)) {
            throw new IllegalStateException("@AuditedOperation requires a Mono return type");
        }
        return Mono.deferContextual(
                context ->
                        ReactiveSecurityContextHolder.getContext()
                                .map(security -> security.getAuthentication())
                                .filter(authentication -> authentication.isAuthenticated())
                                .map(authentication -> authentication.getName())
                                .defaultIfEmpty("anonymous")
                                .flatMap(
                                        actor -> {
                                            List<AuditEventAttribute> attributes =
                                                    attributes(
                                                            operation, invocation.getArgs(), actor);
                                            return source.materialize()
                                                    .flatMap(
                                                            signal ->
                                                                    record(
                                                                                    operation,
                                                                                    attributes,
                                                                                    signal,
                                                                                    context)
                                                                            .thenReturn(signal))
                                                    .dematerialize();
                                        }));
    }

    private Mono<Void> record(
            AuditedOperation operation,
            List<AuditEventAttribute> attributes,
            Signal<?> signal,
            ContextView context) {
        AuditEvent event = event(operation, attributes, signal.get(), signal.getThrowable());
        // If this method joined an outer transaction, defer SUCCESS until that transaction commits.
        // Standalone transactional Monos deliver their signals after transaction cleanup.
        if (event instanceof AuditEvent.Success) {
            return TransactionSynchronizationManager.forCurrentTransaction()
                    .flatMap(
                            manager -> {
                                manager.registerSynchronization(
                                        new TransactionSynchronization() {
                                            @Override
                                            public Mono<Void> afterCommit() {
                                                return Mono.fromRunnable(
                                                        () -> publish(event, context));
                                            }
                                        });
                                return Mono.<Void>empty();
                            })
                    .onErrorResume(
                            NoTransactionException.class,
                            ignored -> Mono.fromRunnable(() -> publish(event, context)));
        }
        return Mono.fromRunnable(() -> publish(event, context));
    }

    private AuditEvent event(
            AuditedOperation operation,
            List<AuditEventAttribute> attributes,
            Object result,
            Throwable failure) {
        String name = operation.value();
        if (failure != null) {
            return failure instanceof AccessDeniedException
                    ? new AuditEvent.Rejected(name, attributes, "access_denied")
                    : new AuditEvent.Failed(name, attributes, "operation_failed");
        }
        if (result instanceof Result<?> outcome) {
            return outcome.<AuditEvent>match(
                    value -> new AuditEvent.Success(name, attributes),
                    reason -> new AuditEvent.Rejected(name, attributes, reason));
        }
        if (result instanceof AuditDecision decision && !decision.auditSucceeded()) {
            return new AuditEvent.Rejected(name, attributes, decision.auditReason());
        }
        return new AuditEvent.Success(name, attributes);
    }

    private List<AuditEventAttribute> attributes(
            AuditedOperation operation, Object[] arguments, String actor) {
        List<AuditEventAttribute> attributes = new ArrayList<>();
        attributes.add(new Attribute("actor", actor));
        if (operation.targetArgument() >= 0) {
            Object target = arguments[operation.targetArgument()];
            if (!operation.targetProperty().isEmpty()) {
                try {
                    target = target.getClass().getMethod(operation.targetProperty()).invoke(target);
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException("Invalid audit target accessor", exception);
                }
            }
            attributes.add(new Attribute("target", String.valueOf(target)));
        }
        return List.copyOf(attributes);
    }

    private void publish(AuditEvent event, ContextView context) {
        String previousRequestId = MDC.get("requestId");
        String previousClientIp = MDC.get("clientIp");
        try {
            restore("requestId", context.getOrDefault("requestId", null));
            restore("clientIp", context.getOrDefault("clientIp", null));
            publisher.publishEvent(event);
        } finally {
            restore("requestId", previousRequestId);
            restore("clientIp", previousClientIp);
        }
    }

    private void restore(String key, String value) {
        if (value == null) MDC.remove(key);
        else MDC.put(key, value);
    }

    private record Attribute(String Key, String Value) implements AuditEventAttribute {}
}
