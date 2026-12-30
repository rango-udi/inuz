package els.inuz.platform.core.contract.error;

public enum CoreError implements ErrorCode {
    INVALID_DATA("INUZ-CORE-E0001"),
    CONFLICT("INUZ-CORE-E0003"),
    CONCURRENT_UPDATE("INUZ-CORE-W0001"),
    NOT_AVAILABLE("INUZ-CORE-W0002"),
    UNEXPECTED("INUZ-CORE-E9999");
    private final String code;

    CoreError(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
