package els.inuz.app.sample;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/** Composition probe only; the security chain denies external GraphQL access in this scaffold. */
@Controller
class FoundationGraphQlController {
    @QueryMapping
    String foundationStatus() {
        return "FOUNDATION_SCAFFOLD";
    }
}
