package onon1101.lendingsystem.order.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import onon1101.lendingsystem.application.currentuser.CurrentUserContext;
import onon1101.lendingsystem.order.create.error.InvalidOrderDatesDomainError;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import reactor.core.publisher.Mono;

class CreateOrderDateLimitsTests {
    @ParameterizedTest
    @CsvSource({
        "2026-12-31T16:00:00Z,2037-01-01,true",
        "2026-12-31T16:00:00Z,2037-01-02,false",
        "2028-02-29T04:00:00Z,2038-02-28,true",
        "2028-02-29T04:00:00Z,2038-03-01,false"
    })
    void enforcesTenCalendarYearsUsingTaipeiDate(
            String now, LocalDate returnDate, boolean accepted) {
        var reader = mock(CreateOrderReader.class);
        var writer = mock(CreateOrderWriter.class);
        var user = new CurrentUserContext(1L, "user", "user", "user@example.com", "active");
        var instant = Instant.parse(now);
        var today = instant.atZone(java.time.ZoneId.of("Asia/Taipei")).toLocalDate();
        var service = new CreateOrderService(reader, writer, permission -> Mono.just(user), () -> instant);
        if (accepted) {
            when(reader.findItemForUpdate("item"))
                    .thenReturn(Mono.just(new CreateOrderReader.OrderItem(10L, 2L, "Item", true)));
            when(writer.create(new CreateOrderWriter.NewOrder(
                    10L, 1L, 2L, "Item", today, returnDate, instant)))
                    .thenReturn(Mono.just("order"));
        }

        var result = service.create(new CreateOrderCommand("item", today, returnDate)).block();
        assertThat(result).isNotNull();
        assertThat(result.isSuccess()).isEqualTo(accepted);
        if (!accepted) {
            assertThat(result.<String>match(value -> "success", code -> code))
                    .isEqualTo(InvalidOrderDatesDomainError.CODE);
            verifyNoInteractions(reader, writer);
        }
    }
}
