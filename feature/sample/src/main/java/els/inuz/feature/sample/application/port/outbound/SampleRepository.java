package els.inuz.feature.sample.application.port.outbound;

import els.inuz.feature.sample.domain.SampleEntry;

import java.util.*;

public interface SampleRepository {
    SampleEntry owned(UUID id, UUID owner);

    List<SampleEntry> list(UUID owner, UUID after, int limit);

    void add(SampleEntry entry);

    void flush();
}
