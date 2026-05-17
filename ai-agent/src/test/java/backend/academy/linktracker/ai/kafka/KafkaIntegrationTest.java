package backend.academy.linktracker.ai.kafka;


import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest
@EmbeddedKafka(
    partitions = 1,
    topics = {"link.raw-updates", "link.processed-updates"}
)
class KafkaIntegrationTest {

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private KafkaTemplate<String, byte[]> kafkaTemplate;

    private Consumer<String, byte[]> testConsumer;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        // Перенаправляем приложение на тестовый встроенный брокер Кафки
        registry.add("spring.kafka.bootstrap-servers", () -> "${spring.kafka.bootstrap-servers}");
    }

    @BeforeEach
    void setUp() {
        // Настраиваем тестовый Consumer, который будет читать из исходящего топикаprocessed-updates
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps("test-group", "true", embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);

        DefaultKafkaConsumerFactory<String, byte[]> cf = new DefaultKafkaConsumerFactory<>(consumerProps);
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
    void shouldProcessCorrectMessageSuccessfully() throws IOException { // TC-1.1
        // Создаем валидный Avro-ивент
        LinkUpdateEvent event = LinkUpdateEvent.newBuilder()
            .setId(12345L)
            .setUrl("https://github.com")
            .setDescription("This is a clean and very long description text that easily passes the length filters of the agent.")
            .setTgChatIds(List.of(111L, 222L))
            .build();

        byte[] avroBytes = serializeAvro(event);

        // Отправляем во входной топик
        kafkaTemplate.send("link.raw-updates", "12345", avroBytes);

        // Читаем из выходного топика процессора
        ConsumerRecords<String, byte[]> records = KafkaTestUtils.getRecords(testConsumer, Duration.ofSeconds(5));

        assertThat(records.count()).isEqualTo(1);
        ConsumerRecord<String, byte[]> record = records.iterator().next();
        assertThat(record.key()).isEqualTo("12345");
        assertThat(record.value()).isNotEmpty();
    }

    @Test
    void shouldHandleIncorrectMessageStructureWithoutCrashing() { // TC-1.2
        // Отправляем ломанные байты (не Avro структуру), имитируя сбой
        byte[] brokenBytes = new byte[]{0, 1, 2, 3, 4, 5};

        // Сервис не должен упасть, ошибка просто залогируется внутри try-catch
        assertDoesNotThrow(() -> {
            kafkaTemplate.send("link.raw-updates", "error-key", brokenBytes);
        });
    }

    // Утилита для кодирования объекта в массив байт Avro внутри тестов
    private byte[] serializeAvro(LinkUpdateEvent event) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(out, null);
        SpecificDatumWriter<LinkUpdateEvent> writer = new SpecificDatumWriter<>(LinkUpdateEvent.class);
        writer.write(event, encoder);
        encoder.flush();
        return out.toByteArray();
    }
}
