package els.inuz.platform.core.contract.error;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Checks that module failures expose stable machine identifiers rather than persistence details.
 */
class BusinessExceptionTest {
    /**
     * Asserts the stored ErrorCode and exception message preserve the same registered identifier.
     */
    @Test
    void errorsCrossModuleBoundariesAsStableCodes() {
        ErrorCode code = () -> "INUZ-SAMPLE-E9999";
        var exception = new BusinessException(code);
        assertSame(code, exception.error());
        assertEquals("INUZ-SAMPLE-E9999", exception.getMessage());
        assertThrows(NullPointerException.class, () -> new BusinessException(null));
    }
}
