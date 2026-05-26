package backend.academy.linktracker.bot;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest(
    properties = {
      "app.external-api.scrapper-url=http://localhost:${wiremock.server.port}",
      "app.external-api.bot-url=http://localhost:${wiremock.server.port}"
    })
@ActiveProfiles("test")
@EnableWireMock
@DirtiesContext
public abstract class IntegrationTest {
  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    String bootstrap = TestContainersConfiguration.KAFKA.getBootstrapServers();
    registry.add("spring.kafka.bootstrap-servers", () -> bootstrap);
    registry.add("spring.kafka.consumer.bootstrap-servers", () -> bootstrap);
    registry.add("spring.kafka.producer.bootstrap-servers", () -> bootstrap);

    registry.add("app.scrapper-url", () -> "http://localhost:${wiremock.server.port}");
    registry.add("app.telegram.url", () -> "http://localhost:${wiremock.server.port}/");
  }
}
