package backend.academy.linktracker.scrapper;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
public abstract class IntegrationTest {

  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {

    registry.add("app.scheduler.enable", () -> "false");

    registry.add("app.external-api.github-url", () -> "http://localhost:8089");
    registry.add("app.external-api.stackoverflow-url", () -> "http://localhost:8089");
    registry.add("app.external-api.bot-url", () -> "http://localhost:8089");
    registry.add("app.stackoverflow.key", () -> "dummy");
    registry.add("app.stackoverflow.access-token", () -> "dummy");
    registry.add("app.github.token", () -> "dummy");

    registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
  }
}
