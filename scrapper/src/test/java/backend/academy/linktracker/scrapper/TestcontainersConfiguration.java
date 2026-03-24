package backend.academy.linktracker.scrapper;

import javax.sql.DataSource;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ResourceLoader;
import org.testcontainers.containers.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  public PostgreSQLContainer<?> postgresContainer() {
    return new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("scrapper")
        .withUsername("postgres")
        .withPassword("postgres");
  }

  @Bean
  public SpringLiquibase liquibase(DataSource dataSource, ResourceLoader resourceLoader) {
    SpringLiquibase liquibase = new SpringLiquibase();
    liquibase.setDataSource(dataSource);

    liquibase.setResourceLoader(resourceLoader);

    liquibase.setChangeLog("classpath:migrations/master.xml");

    liquibase.setShouldRun(true);
    return liquibase;
  }
}
