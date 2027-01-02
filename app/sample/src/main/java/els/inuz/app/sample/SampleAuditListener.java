package els.inuz.app.sample;

import els.inuz.feature.sample.contract.SampleEntryCreated;
import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.notification.contract.delivery.Delivery;
import els.inuz.platform.notification.contract.delivery.InAppNotifications;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.context.MessageSource;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Locale;

/**
 * Post-commit sample-event receiver that establishes its own tenant transaction and deduplicates by
 * event ID.
 *
 * <p>Delivery can occur again after restart. No HTTP thread-local scope is reused, and the explicit
 * listener ID stays stable for persisted publication records.
 */
@Component
class SampleAuditListener {
    /** The boundary used to re-establish trusted event tenant scope after the original commit. */
    private final TenantTransactions transactions;

    /** The transaction-bound append-only audit port. */
    private final AuditTrail audit;

    /** Trusted inbox port; joins the event's tenant transaction and deduplicates delivery. */
    private final InAppNotifications notifications;

    /** Source feature's local message bundles; no HTTP locale is read after commit. */
    private final MessageSource messages;

    /** Wires tenant transactions, audit, inbox and source-message rendering. */
    SampleAuditListener(
            TenantTransactions transactions,
            AuditTrail audit,
            InAppNotifications notifications,
            MessageSource messages) {
        this.transactions = transactions;
        this.audit = audit;
        this.notifications = notifications;
        this.messages = messages;
    }

    /**
     * Handles one trusted creation event after commit, appending audit identifiers and a localized
     * own-inbox message in one transaction. The stable listener ID is retained for stored
     * publications; replay duplicates neither effect.
     */
    @ApplicationModuleListener(id = "sample-entry-audit", propagation = Propagation.NOT_SUPPORTED)
    void created(SampleEntryCreated event) {
        transactions.write(
                event.tenantId(),
                () -> {
                    audit.append(
                            event.eventId(),
                            event.tenantId(),
                            event.actorId(),
                            "sample.entry.created",
                            event.entryId());
                    Locale locale = Locale.forLanguageTag(event.languageTag());
                    String title =
                            messages.getMessage(
                                    "sample.notification.entry-created.title", null, locale);
                    String body =
                            messages.getMessage(
                                    "sample.notification.entry-created.body",
                                    new Object[] {event.entryId().toString()},
                                    locale);
                    notifications.deliver(
                            new Delivery(
                                    event.eventId(),
                                    event.actorId(),
                                    event.actorId(),
                                    event.entryId(),
                                    title,
                                    body,
                                    event.languageTag()));
                    return null;
                });
    }
}
