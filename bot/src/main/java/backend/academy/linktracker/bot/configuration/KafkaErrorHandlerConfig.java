package backend.academy.linktracker.bot.configuration;

import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@Configuration
public class KafkaErrorHandlerConfig {

  @Value("${app.telegram.kafka.retry-attempts:3}")
  private int retryAttempts;

  @Value("${app.telegram.kafka.retry-interval:2s}")
  private String retryInterval;

  @Bean
  public DefaultErrorHandler errorHandler(ProducerFactory<Object, Object> producerFactory) {
    Map<String, Object> props = new HashMap<>(producerFactory.getConfigurationProperties());
    props.put(
        org.apache.kafka.clients.producer.ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
        org.apache.kafka.common.serialization.ByteArraySerializer.class);

    DefaultKafkaProducerFactory<Object, Object> dlqFactory =
        new DefaultKafkaProducerFactory<>(props);
    KafkaTemplate<Object, Object> dlqTemplate = new KafkaTemplate<>(dlqFactory);

    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(dlqTemplate);

    long intervalMs = 2000L;
    try {
      intervalMs = Long.parseLong(retryInterval.replace("s", "")) * 1000;
    } catch (Exception ignored) {
    }

    FixedBackOff backOff = new FixedBackOff(intervalMs, retryAttempts);
    return new DefaultErrorHandler(recoverer, backOff);
  }
}
