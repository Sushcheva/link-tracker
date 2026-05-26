package backend.academy.linktracker.scrapper.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

  private static final String TOPIC_NAME = "updates.topic";

  @Value("${app.kafka.replication-factor:3}")
  private int replicationFactor;

  @Bean
  public NewTopic linkUpdatesTopic() {
    return TopicBuilder.name(TOPIC_NAME).partitions(1).replicas(replicationFactor).build();
  }

  @Bean
  public NewTopic linkUpdatesDlqTopic() {
    return TopicBuilder.name(TOPIC_NAME + "-dlt").partitions(1).replicas(1).build();
  }
}
