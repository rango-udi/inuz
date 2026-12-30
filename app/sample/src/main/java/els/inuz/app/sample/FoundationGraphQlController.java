package els.inuz.app.sample;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * Authenticated composition probe for the selected platform modules; it is not a database-content
 * endpoint.
 */
@Controller
class FoundationGraphQlController {
    /**
     * Resolves the foundationStatus field after the security and operational guards have run.
     *
     * @return the fixed {@code PLATFORM_FOUNDATION} composition marker
     */
    @QueryMapping
    String foundationStatus() {
        return "PLATFORM_FOUNDATION";
    }
}
