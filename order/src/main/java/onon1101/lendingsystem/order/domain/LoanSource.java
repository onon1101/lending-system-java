package onon1101.lendingsystem.order.domain;

import java.util.Objects;

public enum LoanSource {

    REQUEST("request"),

    MANUAL("manual");

    private final String value;

    LoanSource(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static LoanSource fromValue(String value) {
        Objects.requireNonNull(
                value,
                "Loan source must not be null."
        );

        return switch (value) {
            case "request" -> REQUEST;
            case "manual" -> MANUAL;

            default -> throw new IllegalArgumentException(
                    "Unknown loan source: " + value
            );
        };
    }

    public boolean isRequest() {
        return this == REQUEST;
    }

    public boolean isManual() {
        return this == MANUAL;
    }

    public boolean requiresApproval() {
        return this == REQUEST;
    }
}
