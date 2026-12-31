package onon1101.lendingsystem.sharedkernel.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import onon1101.lendingsystem.application.audit.AuditDecision;
import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.audit.AuditedOperation;
import onon1101.lendingsystem.application.audit.OperationAuditAspect;
import onon1101.lendingsystem.shared.domain.DomainError;
import onon1101.lendingsystem.shared.domain.Result;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.transaction.ReactiveTransaction;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionContextManager;
import org.springframework.transaction.reactive.TransactionSynchronization;
import org.springframework.transaction.reactive.TransactionSynchronizationManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

class OperationAuditAspectTests {
    private final List<AuditEvent> events = new ArrayList<>();
    private final ApplicationEventPublisher publisher = event -> events.add((AuditEvent) event);
    private final OperationAuditAspect aspect = new OperationAuditAspect(publisher);

    @Test
    void auditsVoidCompletionWithoutLoggingTokensOrPayloads() throws Throwable {
        Mono<?> audited = audited(Mono.empty());
        assertThat(events).isEmpty();
        audited.contextWrite(
                        ReactiveSecurityContextHolder.withAuthentication(
                                new TestingAuthenticationToken("actor", "secret", "ROLE_MEMBER")))
                .block();
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Success.class);
        AuditEvent.Success event = (AuditEvent.Success) events.getFirst();
        assertThat(event.attribute()).hasSize(2);
        assertThat(event.attribute().getFirst().Value()).isEqualTo("actor");
        assertThat(event.attribute().get(1).Value()).isEqualTo("item-1");
    }

    @Test
    void preservesBusinessRejection() throws Throwable {
        audited(Mono.just(Result.failure(new Rejected()))).block();
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Rejected.class);
        assertThat(((AuditEvent.Rejected) events.getFirst()).reason()).isEqualTo("Item.Conflict");
    }

    @Test
    void preservesExceptionAndRecordsFailure() throws Throwable {
        var failure = new IllegalStateException("sensitive database details");
        Mono<?> source = audited(Mono.error(failure));
        assertThatThrownBy(source::block).isSameAs(failure);
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Failed.class);
        assertThat(((AuditEvent.Failed) events.getFirst()).reason()).isEqualTo("operation_failed");
    }

    @Test
    void classifiesPerImageAndLinkBusinessOutcomes() throws Throwable {
        audited(Mono.just(new RejectedDecision())).block();
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Rejected.class);
    }

    @Test
    void nestedMutationIsOnlySuccessfulAfterCommit() throws Throwable {
        Mono<?> source = audited(Mono.just("updated"));
        TransactionSynchronizationManager.forCurrentTransaction()
                .flatMap(
                        manager -> {
                            manager.initSynchronization();
                            return source.then(
                                    Mono.defer(
                                            () -> {
                                                assertThat(events).isEmpty();
                                                assertThat(manager.getSynchronizations())
                                                        .hasSize(1);
                                                return manager.getSynchronizations()
                                                        .getFirst()
                                                        .afterCommit();
                                            }));
                        })
                .contextWrite(TransactionContextManager.createTransactionContext())
                .block();
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Success.class);
    }

    @Test
    void nestedMutationDoesNotPublishSuccessOnRollback() throws Throwable {
        Mono<?> source = audited(Mono.just("updated"));
        TransactionSynchronizationManager.forCurrentTransaction()
                .flatMap(
                        manager -> {
                            manager.initSynchronization();
                            return source.then(
                                    Mono.defer(
                                            () ->
                                                    manager.getSynchronizations()
                                                            .getFirst()
                                                            .afterCompletion(
                                                                    TransactionSynchronization
                                                                            .STATUS_ROLLED_BACK)));
                        })
                .contextWrite(TransactionContextManager.createTransactionContext())
                .block();
        assertThat(events).isEmpty();
    }

    @Test
    void standaloneCommitFailureIsNotLoggedAsSuccess() throws Throwable {
        var manager = mock(ReactiveTransactionManager.class);
        var transaction = mock(ReactiveTransaction.class);
        var failure = new IllegalStateException("commit failed");
        when(manager.getReactiveTransaction(any())).thenReturn(Mono.just(transaction));
        when(manager.commit(transaction)).thenReturn(Mono.error(failure));
        Mono<?> source =
                audited(TransactionalOperator.create(manager).transactional(Mono.just("updated")));
        assertThatThrownBy(source::block).isSameAs(failure);
        assertThat(events).singleElement().isInstanceOf(AuditEvent.Failed.class);
    }

    private Mono<?> audited(Mono<?> source) throws Throwable {
        var invocation = mock(ProceedingJoinPoint.class);
        when(invocation.proceed()).thenReturn(source);
        when(invocation.getArgs()).thenReturn(new Object[] {"item-1", "secret-token"});
        var annotation =
                getClass().getDeclaredMethod("operation").getAnnotation(AuditedOperation.class);
        return (Mono<?>) aspect.audit(invocation, annotation);
    }

    @AuditedOperation(value = "item_updated", targetArgument = 0)
    private void operation() {}

    private static final class Rejected extends DomainError {
        private Rejected() {
            super("Item.Conflict", "Conflict");
        }
    }

    private record RejectedDecision() implements AuditDecision {
        public boolean auditSucceeded() {
            return false;
        }

        public String auditReason() {
            return "Image.Invalid";
        }
    }
}
