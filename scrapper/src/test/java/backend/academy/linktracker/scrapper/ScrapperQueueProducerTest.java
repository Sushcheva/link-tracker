package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import backend.academy.linktracker.scrapper.service.sender.ScrapperQueueProducer;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {
      "app.use-queue=true",
      "spring.kafka.consumer.auto-offset-reset=earliest",
      "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.ByteArraySerializer"
    })
class ScrapperQueueProducerTest extends IntegrationTest {

  @Autowired private ScrapperQueueProducer producer;

  @Test
  @DisplayName("Должен успешно отправить сообщение в топик Kafka (ручной Avro в byte[])")
  void shouldSendMessageToKafka() throws IOException {
    URI url = URI.create("https://github.com/mariya/test");
    String desc = "New update available";
    List<Long> chats = List.of(123L, 456L);

    producer.sendNotification(url, desc, chats);
    try (KafkaConsumer<String, byte[]> consumer = createTestConsumer()) {
      consumer.subscribe(Collections.singletonList("link.raw-updates"));

      var records = consumer.poll(Duration.ofSeconds(15));
      assertThat(records).as("Сообщение не пришло в топик").isNotEmpty();

      ConsumerRecord<String, byte[]> record = records.iterator().next();
      LinkUpdateEvent event = decodeAvro(record.value());

      assertThat(event.getUrl().toString()).isEqualTo(url.toString());
      assertThat(event.getDescription().toString()).isEqualTo(desc);
      assertThat(event.getTgChatIds()).containsExactlyInAnyOrder(123L, 456L);
      assertThat(event.getAuthor().toString()).isEqualTo("github.com");
    }
  }

  private LinkUpdateEvent decodeAvro(byte[] data) throws IOException {
    BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(data, null);
    SpecificDatumReader<LinkUpdateEvent> reader = new SpecificDatumReader<>(LinkUpdateEvent.class);
    return reader.read(null, decoder);
  }

  private KafkaConsumer<String, byte[]> createTestConsumer() {
    Map<String, Object> props = new HashMap<>();
    props.put(
        ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
        TestcontainersConfiguration.KAFKA.getBootstrapServers());
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group-" + UUID.randomUUID());
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);

    return new KafkaConsumer<>(props);
  }
}
