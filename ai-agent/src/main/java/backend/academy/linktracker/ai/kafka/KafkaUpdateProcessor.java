package backend.academy.linktracker.ai.kafka;

import backend.academy.linktracker.ai.service.Summarizer;
import backend.academy.linktracker.ai.service.UpdateFilterService;
import backend.academy.linktracker.ai.service.UpdateGroupingService;
import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificDatumWriter;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaUpdateProcessor {

  private final UpdateFilterService filterService;
  private final Summarizer summarizer;
  private final UpdateGroupingService groupingService;
  private final KafkaTemplate<String, byte[]> kafkaTemplate;

  @KafkaListener(topics = "link.raw-updates", groupId = "ai-agent-group")
  public void listenRawUpdates(byte[] data) {
    try {
      LinkUpdateEvent event = deserializeAvro(data);
      log.info("Получен Avro-ивент из Kafka: id={}", event.getId());
      String author = event.getAuthor() != null ? event.getAuthor().toString() : null;

      if (!filterService.isEligible(event.getDescription().toString(), author)) {
        log.info("Ивент id={} отфильтрован и проигнорирован (TC-3.2)", event.getId());
        return;
      }

      String rawText = event.getDescription().toString();
      String processedText = summarizer.summarize(rawText);
      event.setDescription(processedText);
      groupingService.addEvent(event, this::sendToProcessedTopic);

    } catch (Exception e) {
      log.error("Ошибка при обработке сообщения из Kafka. Контекст сохранен.", e);
    }
  }

  private void sendToProcessedTopic(LinkUpdateEvent processedEvent) {
    try {
      byte[] outputData = serializeAvro(processedEvent);
      kafkaTemplate.send(
          "link.processed-updates", String.valueOf(processedEvent.getId()), outputData);
      log.info(
          "Событие id={} успешно отправлено в топик link.processed-updates (TC-3.1) с приоритетом {}",
          processedEvent.getId(),
          processedEvent.getPriority());
    } catch (IOException e) {
      log.error("Ошибка serialization при отправке в выходной топик", e);
    }
  }

  private LinkUpdateEvent deserializeAvro(byte[] data) throws IOException {
    BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(data, null);
    SpecificDatumReader<LinkUpdateEvent> reader = new SpecificDatumReader<>(LinkUpdateEvent.class);
    return reader.read(null, decoder);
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
