package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.error.IamError;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
final class SecurityCurrentUser implements CurrentUserProvider {
    public CurrentUser required() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null
                && auth.isAuthenticated()
                && auth.getPrincipal() instanceof CurrentUser user) return user;
        throw new BusinessException(IamError.AUTHENTICATION);
    }
}
