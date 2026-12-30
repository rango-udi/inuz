package els.inuz.platform.core.contract.money;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * An exact decimal amount with an ISO currency code, without conversion or automatic rounding.
 *
 * <pre>{@code
 * Money price = new Money(new BigDecimal("12.50"), "USD");
 * String amount = price.amount().toPlainString(); // "12.50"
 * }</pre>
 *
 * <p>Use a decimal string instead of passing a binary floating-point approximation into BigDecimal.
 *
 * @param amount the non-null exact amount; negative values and scale are domain decisions
 * @param currency the non-null currency accepted by {@link Currency#getInstance(String)}
 */
public record Money(BigDecimal amount, String currency) {
    /**
     * Keeps the supplied decimal and normalizes the currency through the JDK currency registry.
     *
     * @param amount the exact decimal value
     * @param currency the ISO currency identifier, for example {@code USD}
     * @throws NullPointerException if either component is null
     * @throws IllegalArgumentException if the JDK does not recognize the currency
     */
    public Money {
        Objects.requireNonNull(amount);
        currency = Currency.getInstance(Objects.requireNonNull(currency)).getCurrencyCode();
    }
}
