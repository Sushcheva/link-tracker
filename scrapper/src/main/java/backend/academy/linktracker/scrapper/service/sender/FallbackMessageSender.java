package backend.academy.linktracker.scrapper.service.sender;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Primary
@RequiredArgsConstructor
@Slf4j
public class FallbackMessageSender implements MessageSender {

  private final HttpMessageSender httpSender;
  private final ScrapperQueueProducer kafkaSender;

  @Override
  @CircuitBreaker(name = "externalApiCB", fallbackMethod = "sendToKafka")
  public void sendNotification(URI url, String description, List<Long> tgChatIds) {
    log.info("Attempting to send notification via HTTP...");
    httpSender.sendNotification(url, description, tgChatIds);
  }

  public void sendToKafka(URI url, String description, List<Long> tgChatIds, Exception e) {
    log.error("HTTP transport failed ({}). Switching to Kafka fallback...", e.getMessage());
    kafkaSender.sendNotification(url, description, tgChatIds);
  }
}
