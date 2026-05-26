package backend.academy.linktracker.scrapper;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(
    properties = {
      "app.scheduler.enable=false",
      "spring.cache.type=none",
      "resilience4j.retry.instances.externalApiRetry.maxAttempts=3",
      "resilience4j.retry.instances.externalApiRetry.waitDuration=10ms",
      "resilience4j.circuitbreaker.instances.externalApiCB.slidingWindowSize=10",
      "resilience4j.circuitbreaker.instances.externalApiCB.minimumNumberOfCalls=5",
      "resilience4j.circuitbreaker.instances.externalApiCB.failureRateThreshold=50",
      "resilience4j.circuitbreaker.instances.externalApiCB.waitDurationInOpenState=1s",
      "resilience4j.circuitbreaker.instances.externalApiCB.slidingWindowType=COUNT_BASED",
      "resilience4j.ratelimiter.instances.publicApiLimit.limitForPeriod=10",
      "resilience4j.ratelimiter.instances.publicApiLimit.limitRefreshPeriod=1m"
    })
public abstract class IntegrationTest {

  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", TestcontainersConfiguration.POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", TestcontainersConfiguration.POSTGRES::getUsername);
    registry.add("spring.datasource.password", TestcontainersConfiguration.POSTGRES::getPassword);

    registry.add(
        "spring.kafka.bootstrap-servers", TestcontainersConfiguration.KAFKA::getBootstrapServers);

    registry.add("app.kafka.replication-factor", () -> "1");
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    registry.add("app.external-api.github-url", () -> "http://localhost:8089");
    registry.add("app.external-api.stackoverflow-url", () -> "http://localhost:8089");
    registry.add("app.external-api.bot-url", () -> "http://localhost:8089");

    registry.add("app.stackoverflow.key", () -> "dummy");
    registry.add("app.stackoverflow.access-token", () -> "dummy");
    registry.add("app.github.token", () -> "dummy");
    registry.add("spring.kafka.admin.properties.replication.factor", () -> "1");
    registry.add("spring.kafka.admin.properties.min.insync.replicas", () -> "1");
  }
}
