package backend.academy.linktracker.ai.kafka;

import backend.academy.linktracker.ai.service.Summarizer;
import backend.academy.linktracker.ai.service.UpdateFilterService;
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
  private final KafkaTemplate<String, byte[]> kafkaTemplate; // Работаем с byte[]

  @KafkaListener(topics = "link.raw-updates", groupId = "ai-agent-group")
  public void listenRawUpdates(byte[] data) {
    try {
      LinkUpdateEvent event = deserializeAvro(data);
      log.info("Успешно десериализован Avro-ивент: id={}", event.getId());

      if (!filterService.isEligible(event.getDescription().toString(), null)) {
        log.info(
            "Ивент id={} отфильтровано по тексту/стоп-словам и проигнорировано", event.getId());
        return;
      }

      String rawText = event.getDescription().toString();
      String processedText = summarizer.summarize(rawText);

      event.setDescription(processedText);

      byte[] outputData = serializeAvro(event);

      kafkaTemplate.send("link.processed-updates", String.valueOf(event.getId()), outputData);
      log.info(
          "Ивент id={} успешно обработан нейросетью и отправлен в link.processed-updates",
          event.getId());

    } catch (Exception e) {
      log.error("Критическая ошибка (например, битый Avro-пакет) в цепочке обработки Kafka", e);
    }
  }

  // Вспомогательный метод десериализации Avro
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
