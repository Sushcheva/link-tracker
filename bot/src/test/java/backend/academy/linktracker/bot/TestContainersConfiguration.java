package backend.academy.linktracker.bot;

import java.time.Duration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestContainersConfiguration {

  public static final KafkaContainer KAFKA;

  static {
    KAFKA =
        new KafkaContainer(
                DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
                    .asCompatibleSubstituteFor("apache/kafka"))
            .withStartupTimeout(Duration.ofMinutes(2));
    KAFKA.start();
  }

  @Bean
  public KafkaContainer kafkaContainer() {
    return KAFKA;
  }
}
