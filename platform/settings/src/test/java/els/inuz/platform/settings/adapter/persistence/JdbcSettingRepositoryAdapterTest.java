package els.inuz.platform.settings.adapter.persistence;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import els.inuz.platform.settings.application.port.outbound.SettingRepository;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/** Regresses class-based repository proxy creation and refusal of unscoped database access. */
class JdbcSettingRepositoryAdapterTest {
    /** The actual repository must be proxyable with Boot's class-based exception translation. */
    @Test
    void repositoryProxyStartsAndRejectsMissingTransaction() {
        try (var context = new AnnotationConfigApplicationContext()) {
            var dataSource = mock(DataSource.class);
            context.registerBean(JdbcTemplate.class, () -> new JdbcTemplate(dataSource));
            context.registerBean(
                    PersistenceExceptionTranslationPostProcessor.class,
                    () -> {
                        var processor = new PersistenceExceptionTranslationPostProcessor();
                        processor.setProxyTargetClass(true);
                        return processor;
                    });
            context.register(JdbcSettingRepositoryAdapter.class);
            context.refresh();
            var repository = context.getBean(SettingRepository.class);
            assertTrue(AopUtils.isAopProxy(repository));
            assertThrows(IllegalStateException.class, () -> repository.find("sample.flag"));
            verifyNoInteractions(dataSource);
        }
    }
}
