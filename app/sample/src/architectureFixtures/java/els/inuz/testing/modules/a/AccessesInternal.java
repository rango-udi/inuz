package els.inuz.testing.modules.a;

/** Negative module fixture deliberately referencing another module's internal type. */
public class AccessesInternal {
    /** The forbidden target proving that module verification actually rejects internal access. */
    els.inuz.testing.modules.b.internal.Secret invalidDependency;
}
