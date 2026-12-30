package els.inuz.platform.core.contract.money;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/** Exact monetary amount; no implicit conversion or rounding. */
public record Money(BigDecimal amount, String currency) {
    public Money {
        Objects.requireNonNull(amount);
        currency = Currency.getInstance(Objects.requireNonNull(currency)).getCurrencyCode();
    }
}
