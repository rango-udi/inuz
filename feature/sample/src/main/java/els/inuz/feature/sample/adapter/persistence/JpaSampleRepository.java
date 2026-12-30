package els.inuz.feature.sample.adapter.persistence;

import els.inuz.feature.sample.application.port.outbound.SampleRepository;
import els.inuz.feature.sample.domain.SampleEntry;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Repository;

import java.util.*;

/**
 * JPA adapter applying owner and active-row predicates inside the already selected tenant.
 *
 * <p>Repository exception translation allows optimistic-lock failures to reach the API adapter
 * safely. It neither authorizes the caller nor creates its own tenant scope.
 */
@Repository
class JpaSampleRepository implements SampleRepository {
    /** The transaction-bound EntityManager proxy for sample persistence. */
    private final EntityManager em;

    /**
     * Receives the shared JPA proxy for the application DataSource.
     *
     * @param em the transaction-bound entity manager
     */
    JpaSampleRepository(EntityManager em) {
        this.em = em;
    }

    /** {@inheritDoc} */
    public SampleEntry owned(UUID id, UUID owner) {
        var rows =
                em.createQuery(
                                "select e from SampleEntry e where e.id=:id and e.ownerId=:owner"
                                        + " and e.deletedAt is null",
                                SampleEntry.class)
                        .setParameter("id", id)
                        .setParameter("owner", owner)
                        .getResultList();
        return rows.isEmpty() ? null : rows.getFirst();
    }

    /** {@inheritDoc} */
    public List<SampleEntry> list(UUID owner, UUID after, int limit) {
        var query =
                em.createQuery(
                                "select e from SampleEntry e where e.ownerId=:owner and e.deletedAt"
                                        + " is null"
                                        + (after == null ? "" : " and e.id>:after")
                                        + " order by e.id",
                                SampleEntry.class)
                        .setParameter("owner", owner)
                        .setMaxResults(limit);
        if (after != null) query.setParameter("after", after);
        return query.getResultList();
    }

    /** {@inheritDoc} */
    public void add(SampleEntry entry) {
        em.persist(entry);
    }

    /** {@inheritDoc} */
    public void flush() {
        em.flush();
    }
}
