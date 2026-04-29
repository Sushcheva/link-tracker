package backend.academy.linktracker.scrapper;

import backend.academy.linktracker.scrapper.service.sender.ScrapperQueueProducer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;

import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroDeserializerConfig;

@TestPropertySource(properties = {
    "app.use-queue=true",
    "spring.kafka.consumer.auto-offset-reset=earliest"
})
class ScrapperQueueProducerTest extends IntegrationTest {

    @Autowired
    private ScrapperQueueProducer producer;

    @Test
    @DisplayName("Должен успешно отправить сообщение в топик Kafka (Avro)")
    void shouldSendMessageToKafka() {
        URI url = URI.create("https://github.com/mariya/test");
        String desc = "New update available";
        List<Long> chats = List.of(123L, 456L);

        producer.sendNotification(url, desc, chats);

        try (KafkaConsumer<String, LinkUpdateEvent> consumer = createTestConsumer()) {
            consumer.subscribe(Collections.singletonList("updates.topic"));

            var records = consumer.poll(Duration.ofSeconds(15));

            assertThat(records).as("Сообщение не пришло в топик").isNotEmpty();

            ConsumerRecord<String, LinkUpdateEvent> record = records.iterator().next();

            assertThat(record.value().getUrl().toString()).isEqualTo(url.toString());
            assertThat(record.value().getDescription().toString()).isEqualTo(desc);
            assertThat(record.value().getTgChatIds()).containsExactlyInAnyOrder(123L, 456L);
        }
    }

    private KafkaConsumer<String, LinkUpdateEvent> createTestConsumer() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, TestcontainersConfiguration.KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);

        props.put(KafkaAvroDeserializerConfig.SCHEMA_REGISTRY_URL_CONFIG, "mock://http://localhost:8085");
        props.put(KafkaAvroDeserializerConfig.SPECIFIC_AVRO_READER_CONFIG, true);

        return new KafkaConsumer<>(props);
    }
}
