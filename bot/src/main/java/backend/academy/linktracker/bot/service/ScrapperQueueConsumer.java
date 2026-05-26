package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ScrapperQueueConsumer {

  private final NotificationService notificationService;

  @KafkaListener(topics = "link.processed-updates", groupId = "bot-notification-group")
  public void listen(@Payload @Valid LinkUpdateEvent event) {
    log.info(
        "📥 Получено обработанное Avro-событие для URL: {}, Приоритет: {}",
        event.getUrl(),
        event.getPriority());

    notificationService.sendNotification(event);
  }
}
