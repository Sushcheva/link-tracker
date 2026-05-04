package backend.academy.linktracker.scrapper;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {"app.scheduler.enable=false", "spring.cache.type=none"})
public abstract class IntegrationTest {
  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    registry.add("app.external-api.github-url", () -> "http://localhost:8089");
    registry.add("app.external-api.stackoverflow-url", () -> "http://localhost:8089");
    registry.add("app.external-api.bot-url", () -> "http://localhost:8089");
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    registry.add(
        "spring.kafka.bootstrap-servers", TestcontainersConfiguration.KAFKA::getBootstrapServers);
    registry.add("app.stackoverflow.key", () -> "dummy");
    registry.add("app.stackoverflow.access-token", () -> "dummy");
    registry.add("app.github.token", () -> "dummy");
  }
}
