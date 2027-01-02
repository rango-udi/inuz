package els.inuz.platform.notification.adapter.graphql;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.ErrorMessages;
import els.inuz.platform.notification.application.InboxService;
import els.inuz.platform.notification.contract.inbox.NotificationView;

import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;

import java.util.*;

/** Own-inbox GraphQL adapter; recipient and tenant are always obtained from verified identity. */
@Controller
final class NotificationGraphQlController {
    /** Authorization, transaction and audit boundary. */
    private final InboxService service;

    /** Safe localized business errors; stored message content keeps its delivery language. */
    private final ErrorMessages messages;

    /** Receives the inbox use cases and diagnostic resolver. */
    NotificationGraphQlController(InboxService service, ErrorMessages messages) {
        this.service = service;
        this.messages = messages;
    }

    /**
     * Personal acknowledgement input, without a recipient or tenant selector.
     *
     * @param id required notification identity
     */
    record ReadInput(UUID id) {}

    /**
     * Mutation result with one message or recognized user errors.
     *
     * @param notification updated view, or null on business rejection
     * @param userErrors localized safe errors, empty on success
     */
    record Payload(NotificationView notification, List<ErrorMessages.Text> userErrors) {}

    /** Lists a bounded newest-first page for the current actor. */
    @QueryMapping
    InboxService.Connection notifications(
            @Argument int first, @Argument String after, @Argument boolean unreadOnly) {
        return service.list(first, after, unreadOnly);
    }

    /** Returns null for both absent and inaccessible messages. */
    @QueryMapping
    NotificationView notification(@Argument UUID id) {
        return service.find(id);
    }

    /** Counts only the current actor's unread messages. */
    @QueryMapping
    long unreadNotificationCount() {
        return service.unreadCount();
    }

    /** Acknowledges once; only recognized business errors are converted to userErrors. */
    @MutationMapping
    Payload markNotificationRead(@Argument ReadInput input, Locale locale) {
        try {
            return new Payload(service.markRead(input.id()), List.of());
        } catch (BusinessException ex) {
            return new Payload(null, List.of(messages.resolve(ex.error(), locale)));
        }
    }
}
