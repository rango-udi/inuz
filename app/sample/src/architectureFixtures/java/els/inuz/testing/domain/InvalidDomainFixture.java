package els.inuz.testing.domain;

/**
 * Negative ArchUnit fixture deliberately importing a Spring type into domain; never include it in
 * production source sets.
 */
public class InvalidDomainFixture {
    /** The intentional technology dependency that the domain rule must reject. */
    org.springframework.context.ApplicationEventPublisher invalidDependency;
}
