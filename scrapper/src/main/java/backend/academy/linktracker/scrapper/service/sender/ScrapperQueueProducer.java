package backend.academy.linktracker.scrapper.service.sender;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(
    prefix = "app",
    name = "use-queue",
    havingValue = "true",
    matchIfMissing = true)
public class ScrapperQueueProducer implements MessageSender {

  private final KafkaTemplate<String, byte[]> kafkaTemplate;
  private static final String TOPIC = "updates.topic";

  @Override
  public void sendNotification(URI url, String message, List<Long> tgChatIds) {
    LinkUpdateEvent event =
        LinkUpdateEvent.newBuilder()
            .setId(System.currentTimeMillis())
            .setUrl(url.toString())
            .setDescription(message)
            .setTgChatIds(tgChatIds)
            .build();

    try {
      byte[] data = serializeToAvro(event);
      kafkaTemplate.send(TOPIC, url.toString(), data);
      log.info("Successfully sent Avro message to Kafka: {}", url);
    } catch (IOException e) {
      log.error("Failed to serialize LinkUpdateEvent to Avro", e);
      throw new RuntimeException("Serialization error", e);
    }
  }

  private byte[] serializeToAvro(LinkUpdateEvent event) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(out, null);
    SpecificDatumWriter<LinkUpdateEvent> writer = new SpecificDatumWriter<>(LinkUpdateEvent.class);
    writer.write(event, encoder);
    encoder.flush();
    return out.toByteArray();
  }
}
