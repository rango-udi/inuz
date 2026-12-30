package els.inuz.app.sample;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/** Authenticated platform composition probe. */
@Controller
class FoundationGraphQlController {
    @QueryMapping
    String foundationStatus() {
        return "PLATFORM_FOUNDATION";
    }
}
