package backend.academy.linktracker.ai.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import backend.academy.linktracker.ai.TestcontainersConfiguration;
import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class KafkaIntegrationTest {

  @Autowired private KafkaTemplate<String, byte[]> kafkaTemplate;

  private Consumer<String, byte[]> testConsumer;

  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    registry.add(
        "spring.kafka.bootstrap-servers", TestcontainersConfiguration.KAFKA::getBootstrapServers);

    registry.add("ai-agent.grouping.window-ms", () -> "200");
    registry.add("ai-agent.filtering.min-length", () -> "10");
  }

  @BeforeEach
  void setUp() {
    var consumerProps =
        java.util.Map.<String, Object>of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
            TestcontainersConfiguration.KAFKA.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG,
            "ai-agent-test-group",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
            "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
            StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
            ByteArrayDeserializer.class);

    DefaultKafkaConsumerFactory<String, byte[]> cf =
        new DefaultKafkaConsumerFactory<>(consumerProps);
    testConsumer = cf.createConsumer();
    testConsumer.subscribe(Collections.singletonList("link.processed-updates"));
  }

  @AfterEach
  void tearDown() {
    if (testConsumer != null) {
      testConsumer.close();
    }
  }

  @Test
  void shouldProcessCorrectMessageSuccessfully() throws IOException {
    LinkUpdateEvent event =
        LinkUpdateEvent.newBuilder()
            .setId(12345L)
            .setUrl("https://github.com")
            .setDescription(
                "This is a clean and very long description text that easily passes the length filters of the agent.")
            .setTgChatIds(List.of(111L, 222L))
            .build();

    byte[] avroBytes = serializeAvro(event);

    kafkaTemplate.send("link.raw-updates", "12345", avroBytes);

    ConsumerRecords<String, byte[]> records = testConsumer.poll(Duration.ofSeconds(5));

    assertThat(records.count()).isGreaterThanOrEqualTo(1);

    ConsumerRecord<String, byte[]> record = records.iterator().next();
    assertThat(record.key()).isEqualTo("12345");
    assertThat(record.value()).isNotEmpty();
  }

  @Test
  void shouldHandleIncorrectMessageStructureWithoutCrashing() {
    byte[] brokenBytes = new byte[] {0, 1, 2, 3, 4, 5};

    assertDoesNotThrow(
        () -> {
          kafkaTemplate.send("link.raw-updates", "error-key", brokenBytes);
        });
  }

  @Test
  void shouldNotPublishMessageIfItIsFilteredOut() throws IOException {
    LinkUpdateEvent filteredEvent =
        LinkUpdateEvent.newBuilder()
            .setId(99999L)
            .setUrl("https://github.com")
            .setDescription("This is a description containing spam word that must be filtered out.")
            .setTgChatIds(List.of(333L))
            .build();

    byte[] avroBytes = serializeAvro(filteredEvent);
    kafkaTemplate.send("link.raw-updates", "99999", avroBytes);

    ConsumerRecords<String, byte[]> records = testConsumer.poll(Duration.ofSeconds(3));

    boolean containsFilteredId =
        java.util.stream.StreamSupport.stream(records.spliterator(), false)
            .anyMatch(record -> "99999".equals(record.key()));

    assertThat(containsFilteredId)
        .as("Отфильтрованное сообщение не должно попасть в выходной топик")
        .isFalse();
  }

  private byte[] serializeAvro(LinkUpdateEvent event) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(out, null);
    SpecificDatumWriter<LinkUpdateEvent> writer = new SpecificDatumWriter<>(LinkUpdateEvent.class);
    writer.write(event, encoder);
    encoder.flush();
    return out.toByteArray();
  }
}
