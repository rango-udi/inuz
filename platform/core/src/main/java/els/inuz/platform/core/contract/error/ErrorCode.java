package els.inuz.platform.core.contract.error;

/**
 * A stable error or warning identifier carried across module and API boundaries.
 *
 * <p>For example, {@code CoreError.INVALID_DATA.code()} is {@code INUZ-CORE-E0001}; translating a
 * message must not change that value.
 */
public interface ErrorCode {
    /**
     * Identifies the condition independently of the display language.
     *
     * @return the registered machine code, such as {@code INUZ-CORE-E0001}
     */
    String code();
}
