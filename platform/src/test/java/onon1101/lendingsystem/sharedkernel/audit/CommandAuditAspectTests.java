package onon1101.lendingsystem.sharedkernel.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import onon1101.lendingsystem.application.audit.AuditEvent;
import onon1101.lendingsystem.application.audit.AuditedCommand;
import onon1101.lendingsystem.application.audit.CommandAuditAspect;
import onon1101.lendingsystem.application.audit.CommandAuditPolicy;
import onon1101.lendingsystem.shared.command.Command;
import onon1101.lendingsystem.shared.command.CommandResult;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

class CommandAuditAspectTests {

    private final ApplicationContext applicationContext = mock(ApplicationContext.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final TestPolicy policy = mock(TestPolicy.class);
    private final ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
    private final AuditedCommand annotation = mock(AuditedCommand.class);
    private final CommandAuditAspect aspect =
            new CommandAuditAspect(applicationContext, eventPublisher);

    @Test
    void publishesReturnedEventWhenMonoEmits() throws Throwable {
        TestCommand command = new TestCommand();
        TestResult result = new TestResult();
        TestEvent event = new TestEvent();
        arrange(command);
        when(joinPoint.proceed()).thenReturn(Mono.just(result));
        when(policy.onReturned(command, result)).thenReturn(event);

        @SuppressWarnings("unchecked")
        Mono<TestResult> audited = (Mono<TestResult>) aspect.audit(joinPoint, annotation);
        audited.block();

        verify(eventPublisher).publishEvent(event);
    }

    @Test
    void publishesThrownEventWhenMonoFails() throws Throwable {
        TestCommand command = new TestCommand();
        RuntimeException failure = new RuntimeException("failure");
        TestEvent event = new TestEvent();
        arrange(command);
        when(joinPoint.proceed()).thenReturn(Mono.error(failure));
        when(policy.onThrown(command, failure)).thenReturn(event);

        @SuppressWarnings("unchecked")
        Mono<TestResult> audited = (Mono<TestResult>) aspect.audit(joinPoint, annotation);
        assertThatThrownBy(audited::block).isSameAs(failure);

        verify(eventPublisher).publishEvent(event);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void scopesRequestContextToEventPublicationAndRestoresMdc(boolean fails) throws Throwable {
        TestCommand command = new TestCommand();
        TestResult result = new TestResult();
        TestEvent event = new TestEvent();
        RuntimeException failure = new RuntimeException("failure");
        arrange(command);
        when(joinPoint.proceed()).thenReturn(fails ? Mono.error(failure) : Mono.just(result));
        when(policy.onReturned(command, result)).thenReturn(event);
        when(policy.onThrown(command, failure)).thenReturn(event);
        doAnswer(
                        invocation -> {
                            assertThat(MDC.get("requestId")).isEqualTo("request-123");
                            assertThat(MDC.get("clientIp")).isEqualTo("192.0.2.1");
                            assertThat(MDC.get("other")).isEqualTo("preserved");
                            return null;
                        })
                .when(eventPublisher)
                .publishEvent(event);

        var previous = MDC.getCopyOfContextMap();
        try {
            MDC.put("requestId", "outer-request");
            MDC.remove("clientIp");
            MDC.put("other", "preserved");
            Mono<?> audited =
                    ((Mono<?>) aspect.audit(joinPoint, annotation))
                            .contextWrite(
                                    Context.of(
                                            "requestId", "request-123", "clientIp", "192.0.2.1"));
            if (fails) {
                assertThatThrownBy(audited::block).isSameAs(failure);
            } else {
                audited.block();
            }
            verify(eventPublisher).publishEvent(event);
            assertThat(MDC.get("requestId")).isEqualTo("outer-request");
            assertThat(MDC.get("clientIp")).isNull();
            assertThat(MDC.get("other")).isEqualTo("preserved");
        } finally {
            if (previous == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(previous);
            }
        }
    }

    private void arrange(TestCommand command) {
        when(annotation.value()).thenAnswer(ignored -> TestPolicy.class);
        when(applicationContext.getBean(TestPolicy.class)).thenReturn(policy);
        when(joinPoint.getArgs()).thenReturn(new Object[] {command});
    }

    private static final class TestPolicy
            implements CommandAuditPolicy<TestCommand, TestResult, TestEvent> {
        @Override
        public TestEvent onReturned(TestCommand command, TestResult result) {
            return null;
        }

        @Override
        public TestEvent onThrown(TestCommand command, Throwable throwable) {
            return null;
        }
    }

    private record TestCommand() implements Command {}

    private record TestResult() implements CommandResult {}

    private record TestEvent() implements AuditEvent {}
}
