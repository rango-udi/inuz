package els.inuz.platform.core.contract.error;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BusinessExceptionTest {
    @Test
    void errorsCrossModuleBoundariesAsStableCodes() {
        ErrorCode code = () -> "INUZ-SAMPLE-E9999";
        var exception = new BusinessException(code);
        assertSame(code, exception.error());
        assertEquals("INUZ-SAMPLE-E9999", exception.getMessage());
        assertThrows(NullPointerException.class, () -> new BusinessException(null));
    }
}
