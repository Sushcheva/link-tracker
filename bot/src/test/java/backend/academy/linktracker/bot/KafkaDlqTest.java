package backend.academy.linktracker.bot;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import backend.academy.linktracker.bot.service.NotificationService;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext
class KafkaDlqTest {

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private com.pengrad.telegrambot.TelegramBot telegramBot;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        String bootstrap = TestContainersConfiguration.KAFKA.getBootstrapServers();
        registry.add("spring.kafka.bootstrap-servers", () -> bootstrap);
        registry.add("spring.kafka.consumer.bootstrap-servers", () -> bootstrap);
        registry.add("spring.kafka.producer.bootstrap-servers", () -> bootstrap);
        registry.add("spring.kafka.consumer.group-id", () -> "bot-test-group-unique");
        registry.add("spring.kafka.properties.schema.registry.url", () -> "mock://http://localhost:8085");
    }

    @Test
    @DisplayName("1. Ошибка десериализации: битые данные в DLQ")
    void shouldSendToDlqOnDeserializationError() {
        KafkaTemplate<String, String> stringTemplate = createStringTemplate();

        stringTemplate.send("updates.topic", "invalid-avro-data");
        stringTemplate.flush();

        Awaitility.await()
            .atMost(Duration.ofSeconds(20))
            .untilAsserted(() -> {
                try (KafkaConsumer<String, byte[]> consumer = createRawConsumer()) {
                    consumer.subscribe(Collections.singletonList("updates.topic-dlt"));
                    var records = consumer.poll(Duration.ofMillis(1000));
                    assertThat(records).as("Сообщение должно быть в DLT").isNotEmpty();
                }
            });
    }

    @Test
    @DisplayName("2. Ошибка логики: ретраи и DLQ")
    void shouldRetryThenSendToDlqOnLogicError() throws Exception {
        doThrow(new RuntimeException("Service Error"))
            .when(notificationService).sendNotification(any());

        KafkaTemplate<String, LinkUpdateEvent> avroTemplate = createAvroTemplate();

        LinkUpdateEvent event = createEvent();
        avroTemplate.send("updates.topic", event.getUrl().toString(), event).get();
        avroTemplate.flush();

        Awaitility.await()
            .atMost(Duration.ofSeconds(30))
            .untilAsserted(() -> {
                verify(notificationService, atLeastOnce()).sendNotification(any());

                try (KafkaConsumer<String, byte[]> consumer = createRawConsumer()) {
                    consumer.subscribe(Collections.singletonList("updates.topic-dlt"));
                    var records = consumer.poll(Duration.ofMillis(1000));
                    assertThat(records).isNotEmpty();
                }
            });
    }

    private KafkaTemplate<String, String> createStringTemplate() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, TestContainersConfiguration.KAFKA.getBootstrapServers());
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props, new StringSerializer(), new StringSerializer()));
    }

    private KafkaTemplate<String, LinkUpdateEvent> createAvroTemplate() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, TestContainersConfiguration.KAFKA.getBootstrapServers());
        props.put("schema.registry.url", "mock://http://localhost:8085");

        var avroSerializer = (org.apache.kafka.common.serialization.Serializer<LinkUpdateEvent>)
            (org.apache.kafka.common.serialization.Serializer<?>) new io.confluent.kafka.serializers.KafkaAvroSerializer();

        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props, new StringSerializer(), avroSerializer));
    }

    private LinkUpdateEvent createEvent() {
        return LinkUpdateEvent.newBuilder()
            .setId(1L)
            .setUrl("http://test.com")
            .setDescription("Update")
            .setTgChatIds(List.of(123L))
            .build();
    }

    private KafkaConsumer<String, byte[]> createRawConsumer() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, TestContainersConfiguration.KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "raw-group-" + System.nanoTime());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new KafkaConsumer<>(props, new StringDeserializer(), new ByteArrayDeserializer());
    }

    private KafkaConsumer<String, Object> createAvroConsumer() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, TestContainersConfiguration.KAFKA.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "avro-group-" + System.nanoTime());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        props.put("schema.registry.url", "mock://http://localhost:8085");
        props.put("specific.avro.reader", "true");

        StringDeserializer keyDeserializer = new StringDeserializer();
        KafkaAvroDeserializer valueDeserializer = new KafkaAvroDeserializer();

        valueDeserializer.configure(props, false);

        return new KafkaConsumer<>(props, keyDeserializer, valueDeserializer);
    }
}
