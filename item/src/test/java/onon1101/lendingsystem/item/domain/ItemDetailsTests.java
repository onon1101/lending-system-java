package onon1101.lendingsystem.item.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ItemDetailsTests {
    @ParameterizedTest
    @ValueSource(strings = {"USD", "JPY", "TWD", "CNY"})
    void supportsOnlyConfiguredCurrenciesAndNormalizesInput(String currency) {
        var details = new ItemDetails(
                " " + currency.toLowerCase(java.util.Locale.ROOT) + " ",
                new BigDecimal("100"), 1, false, null, null, null, null);
        assertThat(details.purchaseCurrency()).isEqualTo(currency);
        assertThat(details.purchasePrice()).isEqualTo(new BigDecimal("100.00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"EUR", "RMB", "GBP", "US", "USDT"})
    void rejectsUnsupportedCurrencies(String currency) {
        assertThatThrownBy(() -> new ItemDetails(
                currency, BigDecimal.ONE, 1, false, null, null, null, null))
                .isInstanceOf(ItemDomainException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "100000000", "1.001"})
    void rejectsPricesOutsideDatabasePrecision(String price) {
        assertThatThrownBy(() -> new ItemDetails(
                "TWD", new BigDecimal(price), 1, false, null, null, null, null))
                .isInstanceOf(ItemDomainException.class);
    }
}
