package backend.academy.linktracker.scrapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import backend.academy.linktracker.scrapper.service.sender.FallbackMessageSender;
import backend.academy.linktracker.scrapper.service.sender.HttpMessageSender;
import backend.academy.linktracker.scrapper.service.sender.ScrapperQueueProducer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class FallbackMessageSenderTest extends IntegrationTest {

  @Autowired private FallbackMessageSender fallbackMessageSender;

  @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;

  @MockitoBean(name = "httpSender")
  private HttpMessageSender httpSender;

  @MockitoBean(name = "kafkaSender")
  private ScrapperQueueProducer kafkaSender;

  private CircuitBreaker circuitBreaker;

  @BeforeEach
  void setUp() {
    circuitBreaker = circuitBreakerRegistry.circuitBreaker("externalApiCB");
    circuitBreaker.reset();
  }

  @Test
  @DisplayName("HTTP Сценарий: Когда Circuit Breaker CLOSED, уведомление идет через HTTP")
  void shouldSendViaHttpWhenCircuitBreakerIsClosed() {
    URI url = URI.create("https://github.com/owner/repo");
    String desc = "New update available";
    List<Long> chats = List.of(123L);
    circuitBreaker.transitionToClosedState();
    fallbackMessageSender.sendNotification(url, desc, chats);
    verify(httpSender).sendNotification(url, desc, chats);
    verifyNoInteractions(kafkaSender);
  }

  @Test
  @DisplayName("Kafka Сценарий 1: Когда Circuit Breaker OPEN, вызов сразу уходит в Kafka")
  void shouldFallbackToKafkaWhenCircuitBreakerIsOpen() {
    URI url = URI.create("https://github.com/owner/repo");
    String desc = "New update available";
    List<Long> chats = List.of(123L);
    circuitBreaker.transitionToOpenState();
    fallbackMessageSender.sendNotification(url, desc, chats);
    verifyNoInteractions(httpSender);
    verify(kafkaSender).sendNotification(url, desc, chats);
  }

  @Test
  @DisplayName(
      "Kafka Сценарий 2: Если HTTP упал с ошибкой, срабатывает fallbackMethod и шлет в Kafka")
  void shouldFallbackToKafkaWhenHttpSenderFails() {
    URI url = URI.create("https://github.com/owner/repo");
    String desc = "New update available";
    List<Long> chats = List.of(123L);

    doThrow(new RuntimeException("Bot service is unreachable"))
        .when(httpSender)
        .sendNotification(any(), any(), any());
    circuitBreaker.transitionToClosedState();
    fallbackMessageSender.sendNotification(url, desc, chats);
    verify(httpSender).sendNotification(url, desc, chats);
    verify(kafkaSender).sendNotification(url, desc, chats);
  }
}
