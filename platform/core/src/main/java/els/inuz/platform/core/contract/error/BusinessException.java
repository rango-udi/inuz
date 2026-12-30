package els.inuz.platform.core.contract.error;

import java.util.Objects;

/** A public module boundary carrying a code, never persistence exceptions or private data. */
public final class BusinessException extends RuntimeException {
    private final ErrorCode error;

    public BusinessException(ErrorCode error) {
        super(Objects.requireNonNull(error).code());
        this.error = error;
    }

    public ErrorCode error() {
        return error;
    }
}
