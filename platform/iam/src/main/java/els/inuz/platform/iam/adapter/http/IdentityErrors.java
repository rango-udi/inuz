package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;

import jakarta.servlet.http.*;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestControllerAdvice(basePackageClasses = IdentityController.class)
class IdentityErrors {
    private final HttpErrors errors;

    IdentityErrors(HttpErrors errors) {
        this.errors = errors;
    }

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

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        DataIntegrityViolationException.class,
        IllegalArgumentException.class
    })
    void invalid(Exception ex, HttpServletRequest q, HttpServletResponse s) throws IOException {
        errors.write(q, s, 400, CoreError.INVALID_DATA);
    }

    @ExceptionHandler(Exception.class)
    void unexpected(Exception ex, HttpServletRequest q, HttpServletResponse s) throws IOException {
        errors.write(q, s, 500, CoreError.UNEXPECTED);
    }
}
