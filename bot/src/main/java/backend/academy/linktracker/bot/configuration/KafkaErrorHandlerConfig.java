package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;
import org.springframework.lang.NonNull;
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
      log.warn("Failed to parse retry interval, using default 2s");
    }

    FixedBackOff backOff = new FixedBackOff(intervalMs, retryAttempts);
    return new DefaultErrorHandler(recoverer, backOff);
  }

  @Bean
  public RecordMessageConverter avroConverter() {
    return new StringJacksonJsonMessageConverter() {
      @Override
      public @NonNull Object extractAndConvertValue(
          @NonNull ConsumerRecord<?, ?> record, @NonNull Type type) {
        Object value = record.value();
        if (!(value instanceof byte[] data)) {
          throw new RuntimeException(
              "Expected byte array from Kafka, but got: "
                  + (value != null ? value.getClass().getName() : "null"));
        }

        try {
          BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(data, null);
          SpecificDatumReader<LinkUpdateEvent> reader =
              new SpecificDatumReader<>(LinkUpdateEvent.class);
          return reader.read(null, decoder);
        } catch (IOException e) {
          log.error("Avro deserialization failed", e);
          throw new RuntimeException("Deserialization error", e);
        }
      }
    };
  }
}
