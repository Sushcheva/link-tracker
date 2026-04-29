package backend.academy.linktracker.scrapper.service.sender;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate; // Важный импорт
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
  private final KafkaTemplate<String, LinkUpdateEvent> kafkaTemplate;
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

    kafkaTemplate.send("updates.topic", url.toString(), event);
  }
}
