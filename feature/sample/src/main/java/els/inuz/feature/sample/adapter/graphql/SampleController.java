package els.inuz.feature.sample.adapter.graphql;

import els.inuz.feature.sample.application.SampleService;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.core.contract.error.ErrorMessages;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;

import java.util.*;
import java.util.function.Supplier;

/**
 * Maps the sample GraphQL fields to authenticated use cases and localized mutation userErrors.
 *
 * <p>For an authenticated request, {@code mutation { createSampleEntry(input: {title: "First",
 * body: ""}) { entry { id version } userErrors { code message action } } }} either returns an entry
 * or business user errors. Unexpected execution failures are handled by the platform resolver.
 */
@Controller
class SampleController {
    /** The authorization and transaction boundary for every sample operation. */
    private final SampleService service;

    /** The source of localized business messages without changing diagnostic codes. */
    private final ErrorMessages messages;

    /** Wires the use-case service and error-message resolver supplied by Spring. */
    SampleController(SampleService service, ErrorMessages messages) {
        this.service = service;
        this.messages = messages;
    }

    /**
     * GraphQL creation input; tenant and owner are intentionally not client fields.
     *
     * @param title the required new title
     * @param body the required content, allowing an empty string
     * @param parentId the optional active parent within the same verified owner and tenant
     */
    record Input(String title, String body, UUID parentId) {}

    /**
     * GraphQL replacement text and optimistic-lock precondition.
     *
     * @param id the entry to change
     * @param title the required replacement title
     * @param body the required replacement content
     * @param version the version most recently read by the client
     */
    record Update(UUID id, String title, String body, long version) {}

    /**
     * GraphQL soft-deletion request with a version precondition.
     *
     * @param id the entry to soft-delete
     * @param version the version most recently read by the client
     */
    record Delete(UUID id, long version) {}

    /**
     * A mutation result containing either an entry or recognized business errors.
     *
     * @param entry the changed entry on success, or null on a recognized failure
     * @param userErrors the localized business failures; empty on success
     */
    record Payload(SampleService.Entry entry, List<ErrorMessages.Text> userErrors) {}

    /**
     * Resolves one nullable entry view; missing and inaccessible resources have the same result.
     */
    @QueryMapping
    SampleService.Entry sampleEntry(@Argument UUID id) {
        return service.find(id);
    }

    /** Resolves a forward owner-scoped page with the input page bound and cursor. */
    @QueryMapping
    SampleService.Connection sampleEntries(@Argument int first, @Argument String after) {
        return service.list(first, after);
    }

    /**
     * Maps validated GraphQL input to creation and converts business failures into the payload's
     * userErrors.
     */
    @MutationMapping
    Payload createSampleEntry(@Argument Input input, Locale locale) {
        return result(
                () -> service.create(input.title(), input.body(), input.parentId(), locale),
                locale);
    }

    /**
     * Passes the expected version to the use case; business and optimistic-lock failures become
     * localized userErrors.
     */
    @MutationMapping
    Payload updateSampleEntry(@Argument Update input, Locale locale) {
        return result(
                () -> service.update(input.id(), input.title(), input.body(), input.version()),
                locale);
    }

    /** Requests version-checked soft deletion without accepting tenant or owner parameters. */
    @MutationMapping
    Payload deleteSampleEntry(@Argument Delete input, Locale locale) {
        return result(() -> service.remove(input.id(), input.version()), locale);
    }

    /**
     * Builds a successful payload or maps recognized business/version failures; unrecognized
     * exceptions continue to the platform error resolver.
     */
    private Payload result(Supplier<SampleService.Entry> action, Locale locale) {
        try {
            return new Payload(action.get(), List.of());
        } catch (BusinessException ex) {
            return new Payload(null, List.of(messages.resolve(ex.error(), locale)));
        } catch (OptimisticLockingFailureException ex) {
            return new Payload(
                    null, List.of(messages.resolve(CoreError.CONCURRENT_UPDATE, locale)));
        }
    }
}
