package els.inuz.feature.sample.adapter.persistence;

import els.inuz.feature.sample.application.port.outbound.SampleRepository;
import els.inuz.feature.sample.domain.SampleEntry;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
class JpaSampleRepository implements SampleRepository {
    private final EntityManager em;

    JpaSampleRepository(EntityManager em) {
        this.em = em;
    }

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

    public void add(SampleEntry entry) {
        em.persist(entry);
    }

    public void flush() {
        em.flush();
    }
}
