package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;

import jakarta.servlet.http.*;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/** Controller advice for identity endpoint failures, delegating formatting to HttpErrors. */
@RestControllerAdvice(basePackageClasses = IdentityController.class)
class IdentityErrors {
    /** The shared safe JSON error writer. */
    private final HttpErrors errors;

    /** Receives the shared HTTP error formatter. */
    IdentityErrors(HttpErrors errors) {
        this.errors = errors;
    }

    /**
     * Maps authentication/token failures to 401, denied permission to 403, rate limits to 429 and
     * other business conditions to 400.
     */
    @ExceptionHandler(BusinessException.class)
    void business(BusinessException ex, HttpServletRequest q, HttpServletResponse s)
            throws IOException {
        String code = ex.error().code();
        int status =
                code.equals("INUZ-IAM-W0001")
                        ? 429
                        : code.equals("INUZ-IAM-E0001")
                                        || code.equals("INUZ-IAM-E0002")
                                        || code.equals("INUZ-IAM-E0003")
                                ? 401
                                : code.equals("INUZ-IAM-E0004") ? 403 : 400;
        errors.write(q, s, status, ex.error());
    }

    /**
     * Returns the generic invalid-data code with status 400 for malformed JSON, argument or
     * integrity failures without exposing the cause.
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        DataIntegrityViolationException.class,
        IllegalArgumentException.class
    })
    void invalid(Exception ex, HttpServletRequest q, HttpServletResponse s) throws IOException {
        errors.write(q, s, 400, CoreError.INVALID_DATA);
    }

    /** Returns a generic 500 code and trace ID; no exception text is written into the response. */
    @ExceptionHandler(Exception.class)
    void unexpected(Exception ex, HttpServletRequest q, HttpServletResponse s) throws IOException {
        errors.write(q, s, 500, CoreError.UNEXPECTED);
    }
}
