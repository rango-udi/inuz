package els.inuz.feature.sample.application.port.outbound;

import els.inuz.feature.sample.domain.SampleEntry;

import java.util.*;

/**
 * Persistence port for the sample module's own rows.
 *
 * <p>Call from TenantTransactions after authorization. The implementation relies on Hibernate
 * tenant selection and PostgreSQL RLS in addition to the explicit owner and soft-deletion
 * predicates.
 */
public interface SampleRepository {
    /**
     * Finds an active row owned by the supplied account in the already selected tenant.
     *
     * @param id the requested entry ID
     * @param owner the authenticated account ID
     * @return the row, or null when absent, deleted or owned by someone else
     */
    SampleEntry owned(UUID id, UUID owner);

    /**
     * Reads active owner rows in ascending UUID order for keyset pagination.
     *
     * @param owner the authenticated account ID
     * @param after the exclusive UUID position, or null for the first page
     * @param limit the maximum fetched rows, including a look-ahead row when requested
     * @return the matching ordered rows, possibly empty
     */
    List<SampleEntry> list(UUID owner, UUID after, int limit);

    /**
     * Attaches a new entry to the current persistence context without committing.
     *
     * @param entry the validated unpersisted domain object
     */
    void add(SampleEntry entry);

    /**
     * Flushes the current persistence context so identities, version conflicts and database
     * constraints are observed before returning from the use case.
     */
    void flush();
}
