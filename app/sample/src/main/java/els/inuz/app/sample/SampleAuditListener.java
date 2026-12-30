package els.inuz.app.sample;

import els.inuz.feature.sample.contract.SampleEntryCreated;
import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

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

    /** Wires the independent tenant transaction and audit ports for event delivery. */
    SampleAuditListener(TenantTransactions transactions, AuditTrail audit) {
        this.transactions = transactions;
        this.audit = audit;
    }

    /**
     * Handles one trusted creation event after commit, appending identifiers only with its stable
     * event ID. Duplicate delivery does not create a second audit row.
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
                    return null;
                });
    }
}
