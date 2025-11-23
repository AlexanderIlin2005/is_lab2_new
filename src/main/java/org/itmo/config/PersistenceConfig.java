package org.itmo.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.DefaultPersistenceUnitManager;
import jakarta.persistence.spi.PersistenceUnitInfo;
import org.springframework.orm.jpa.vendor.EclipseLinkJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
public class PersistenceConfig {

    private final ResourceLoader resourceLoader;

    public PersistenceConfig(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    private Properties getJpaPropertiesFromXml() {
        DefaultPersistenceUnitManager persistenceUnitManager = new DefaultPersistenceUnitManager();
        persistenceUnitManager.setResourceLoader(this.resourceLoader);
        persistenceUnitManager.setPersistenceXmlLocations("classpath:META-INF/persistence.xml");
        persistenceUnitManager.preparePersistenceUnitInfos();

        PersistenceUnitInfo info = persistenceUnitManager.obtainDefaultPersistenceUnitInfo();

        if (info != null) {
            return info.getProperties();
        }
        return new Properties();
    }

    // ✅ Конфигурация HikariCP, использующая свойства из XML
    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource() {
        Properties jpaProperties = getJpaPropertiesFromXml();

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(jpaProperties.getProperty("jakarta.persistence.jdbc.url"));
        config.setUsername(jpaProperties.getProperty("jakarta.persistence.jdbc.user"));
        config.setPassword(jpaProperties.getProperty("jakarta.persistence.jdbc.password"));
        config.setDriverClassName(jpaProperties.getProperty("jakarta.persistence.jdbc.driver"));

        // Параметры пула HikariCP
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        config.setConnectionTestQuery("SELECT 1");

        return new HikariDataSource(config);
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(dataSource); // <- Важно!

        em.setPersistenceUnitName("my-persistence-unit");

        EclipseLinkJpaVendorAdapter vendorAdapter = new EclipseLinkJpaVendorAdapter();
        vendorAdapter.setDatabasePlatform("org.eclipse.persistence.platform.database.PostgreSQLPlatform");
        vendorAdapter.setGenerateDdl(false);
        em.setJpaVendorAdapter(vendorAdapter);

        Properties finalProperties = new Properties();
        Properties xmlProperties = getJpaPropertiesFromXml();

        // ✅ 1. ПЕРЕДАЕМ УЧЕТНЫЕ ДАННЫЕ В СВОЙСТВА (Обязательно для DefaultConnector)
        finalProperties.setProperty("jakarta.persistence.jdbc.url", xmlProperties.getProperty("jakarta.persistence.jdbc.url"));
        finalProperties.setProperty("jakarta.persistence.jdbc.user", xmlProperties.getProperty("jakarta.persistence.jdbc.user"));
        finalProperties.setProperty("jakarta.persistence.jdbc.password", xmlProperties.getProperty("jakarta.persistence.jdbc.password"));
        finalProperties.setProperty("jakarta.persistence.jdbc.driver", xmlProperties.getProperty("jakarta.persistence.jdbc.driver"));


        // ❌ 2. УДАЛЯЕМ ВСЕ СВОЙСТВА, АКТИВИРУЮЩИЕ ServerSession/ExternalPool
        // Больше не используем: eclipselink.target-server, eclipselink.connection-pool, eclipselink.non-jta-data-source.
        // Их наличие провоцирует баг.


        // ✅ 3. ОСТАВЛЯЕМ CUSTOMIZER В КАЧЕСТВЕ ПОСЛЕДНЕГО РУБЕЖА:
        finalProperties.setProperty("eclipselink.session.customizer", "org.itmo.config.EclipseLinkCustomizer");

        // 4. Остальные свойства (без изменений)
        finalProperties.setProperty("eclipselink.weaving", "false");
        finalProperties.setProperty("jakarta.persistence.sharedCache.mode", "ENABLE_SELECTIVE");
        finalProperties.setProperty("eclipselink.cache.shared.default", "true");
        finalProperties.setProperty("eclipselink.cache.type.default", "WEAK");
        finalProperties.setProperty("eclipselink.jcache.config.location", "classpath:ehcache.xml");
        finalProperties.setProperty("eclipselink.logging.level.cache", "FINE");
        finalProperties.setProperty("eclipselink.logging.parameters", "true");


        em.setJpaProperties(finalProperties);
        return em;
    }

    // Настройка Транзакционного Менеджера
    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        JpaTransactionManager transactionManager = new JpaTransactionManager();
        transactionManager.setEntityManagerFactory(entityManagerFactory);
        return transactionManager;
    }
}