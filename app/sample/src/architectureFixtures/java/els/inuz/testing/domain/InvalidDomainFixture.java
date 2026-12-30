package els.inuz.testing.domain;

/** Deliberately invalid test fixture used to prove the architecture guard detects a violation. */
public class InvalidDomainFixture {
    org.springframework.context.ApplicationEventPublisher invalidDependency;
}
