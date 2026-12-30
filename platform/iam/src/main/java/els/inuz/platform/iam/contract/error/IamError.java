package els.inuz.platform.iam.contract.error;

import els.inuz.platform.core.contract.error.ErrorCode;

public enum IamError implements ErrorCode {
    AUTHENTICATION("INUZ-IAM-E0001"),
    TOKEN("INUZ-IAM-E0002"),
    REFRESH("INUZ-IAM-E0003"),
    DENIED("INUZ-IAM-E0004"),
    KEY("INUZ-IAM-E0005"),
    RATE_LIMIT("INUZ-IAM-W0001"),
    PASSWORD("INUZ-IAM-W0002");
    private final String code;

    IamError(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
