package onon1101.lendingsystem.item.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Set;

public record ItemDetails(
        String purchaseCurrency,
        BigDecimal purchasePrice,
        int quantity,
        boolean isAdult,
        String material,
        String author,
        String circle,
        LocalDate purchaseDate) {

    private static final Set<String> SUPPORTED_CURRENCIES =
            Set.of("USD", "JPY", "TWD", "CNY");

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("99999999.99");

    public ItemDetails {
        purchaseCurrency = normalizeText(purchaseCurrency);
        material = normalizeText(material);
        author = normalizeText(author);
        circle = normalizeText(circle);

        if ((purchaseCurrency == null) != (purchasePrice == null)) {
            throw new ItemDomainException(
                    "Purchase currency and price must be provided together.");
        }

        if (purchaseCurrency != null) {
            purchaseCurrency = purchaseCurrency.toUpperCase(Locale.ROOT);

            if (!SUPPORTED_CURRENCIES.contains(purchaseCurrency)) {
                throw new ItemDomainException(
                        "Purchase currency must be USD, JPY, TWD, or CNY.");
            }
        }

        if (purchasePrice != null) {
            if (purchasePrice.signum() < 0
                    || purchasePrice.compareTo(MAX_PRICE) > 0) {
                throw new ItemDomainException(
                        "Purchase price must be between 0 and 99999999.99.");
            }

            try {
                purchasePrice = purchasePrice.setScale(2, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new ItemDomainException(
                        "Purchase price must have at most two decimal places.");
            }
        }

        if (quantity < 1) {
            throw new ItemDomainException(
                    "Quantity must be at least one.");
        }

        validateLength(material, "Material");
        validateLength(author, "Author");
        validateLength(circle, "Circle");
    }

    public static ItemDetails empty() {
        return new ItemDetails(null, null, 1, false, null, null, null, null);
    }

    private static String normalizeText(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.strip();
        return normalized.isEmpty() ? null : normalized;
    }

    private static void validateLength(String value, String field) {
        if (value != null && value.length() > 255) {
            throw new ItemDomainException(
                    field + " must not exceed 255 characters.");
        }
    }
}
