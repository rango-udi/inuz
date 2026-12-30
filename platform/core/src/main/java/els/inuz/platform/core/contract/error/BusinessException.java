package els.inuz.platform.core.contract.error;

import java.util.Objects;

/**
 * A business failure that carries a registered code instead of a persistence exception or private
 * data.
 *
 * <pre>{@code
 * throw new BusinessException(CoreError.INVALID_DATA);
 * }</pre>
 *
 * <p>API adapters resolve the code into localized text. The exception message contains the code
 * only.
 */
public final class BusinessException extends RuntimeException {
    /** The non-null condition exposed to callers and error adapters. */
    private final ErrorCode error;

    /**
     * Binds a condition and uses its code as the exception message.
     *
     * @param error the non-null registered business condition
     * @throws NullPointerException if the condition is null
     */
    public BusinessException(ErrorCode error) {
        super(Objects.requireNonNull(error).code());
        this.error = error;
    }

    /**
     * Exposes the condition for localization and API mapping.
     *
     * @return the same condition supplied at construction
     */
    public ErrorCode error() {
        return error;
    }
}
