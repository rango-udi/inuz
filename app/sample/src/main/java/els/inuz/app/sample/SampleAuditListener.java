package els.inuz.app.sample;

import els.inuz.feature.sample.contract.SampleEntryCreated;
import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
class SampleAuditListener {
    private final TenantTransactions transactions;
    private final AuditTrail audit;

    SampleAuditListener(TenantTransactions transactions, AuditTrail audit) {
        this.transactions = transactions;
        this.audit = audit;
    }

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
