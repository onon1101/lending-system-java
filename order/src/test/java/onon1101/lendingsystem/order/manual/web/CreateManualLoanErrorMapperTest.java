package onon1101.lendingsystem.order.manual.web;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;
import onon1101.lendingsystem.order.manual.error.CreateManualLoanDomainError;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CreateManualLoanErrorMapperTest {
    static Stream<Arguments> mappings() {
        return Stream.of(
                Arguments.of(CreateManualLoanDomainError.itemNotFound().code(), HttpStatus.NOT_FOUND),
                Arguments.of(CreateManualLoanDomainError.borrowerNotFound().code(), HttpStatus.NOT_FOUND),
                Arguments.of(CreateManualLoanDomainError.itemUnavailable().code(), HttpStatus.CONFLICT),
                Arguments.of(CreateManualLoanDomainError.activeLoanExists().code(), HttpStatus.CONFLICT),
                Arguments.of(CreateManualLoanDomainError.historyOverlap().code(), HttpStatus.CONFLICT),
                Arguments.of(CreateManualLoanDomainError.borrowedAtInFuture().code(), HttpStatus.BAD_REQUEST),
                Arguments.of(CreateManualLoanDomainError.BORROWED_AT_REQUIRED, HttpStatus.BAD_REQUEST),
                Arguments.of(CreateManualLoanDomainError.RETURNED_AT_IN_FUTURE, HttpStatus.BAD_REQUEST),
                Arguments.of(CreateManualLoanDomainError.RETURNED_AT_BEFORE_BORROWED_AT, HttpStatus.BAD_REQUEST),
                Arguments.of(CreateManualLoanDomainError.noteTooLong().code(), HttpStatus.BAD_REQUEST));
    }

    @ParameterizedTest
    @MethodSource("mappings")
    void mapsError(String code, HttpStatus expected) {
        assertEquals(expected, CreateManualLoanErrorMapper.statusFor(code));
    }

    @Test
    void rejectsUnknown() {
        assertThrows(IllegalStateException.class, () -> CreateManualLoanErrorMapper.statusFor("Unknown"));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> CreateManualLoanErrorMapper.statusFor(null));
    }
}
