package backend.academy.linktracker.scrapper;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.LinkUpdaterScheduler;
import backend.academy.linktracker.scrapper.service.sender.HttpMessageSender;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WireMockTest(httpPort = 8089)
@TestPropertySource(
    properties = {"app.scheduler.enable=true", "app.scheduler.interval=1d", "app.use-queue=true"})
class LinkUpdaterSchedulerTest extends IntegrationTest {

  @Autowired private LinkUpdaterScheduler scheduler;

  @Autowired private LinkRepository repository;

  @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;

  @MockitoBean(name = "httpSender")
  private HttpMessageSender httpSender;

  @BeforeEach
  void setUp() {
    List.of(42L, 43L, 44L, 999L)
        .forEach(
            chatId -> {
              try {
                repository.removeChat(chatId);
              } catch (Exception ignored) {
              }
            });

    circuitBreakerRegistry.circuitBreaker("externalApiCB").reset();
  }

  @Test
  @DisplayName("Должен обнаружить обновление в GitHub и вызвать MessageSender")
  void shouldDetectUpdateAndSendNotification() {
    long chatId = 42L;
    URI githubUrl = URI.create("https://github.com/owner/repo");
    repository.registerChat(chatId);
    repository.addLink(chatId, githubUrl, List.of());
    repository.updateLastCheckTime(githubUrl, OffsetDateTime.now().minusDays(1));

    String nowIso = OffsetDateTime.now().withNano(0).toString();

    stubFor(
        get(urlEqualTo("/repos/owner/repo"))
            .willReturn(
                okJson(
                    """
                    {
                      "name": "repo",
                      "updated_at": "%s",
                      "owner": { "login": "owner" }
                    }
                    """
                        .formatted(nowIso))));

    scheduler.update();
    verify(httpSender, timeout(5000))
        .sendNotification(
            eq(githubUrl),
            argThat(msg -> msg.contains("GitHub") || msg.contains("Репозиторий")),
            anyList());
  }

  @Test
  @DisplayName("Должен обнаружить активность на StackOverflow")
  void shouldDetectStackOverflowUpdate() {
    long chatId = 43L;
    URI soUrl = URI.create("https://stackoverflow.com/questions/12345");
    repository.registerChat(chatId);
    repository.addLink(chatId, soUrl, List.of());
    repository.updateLastCheckTime(soUrl, OffsetDateTime.now().minusDays(1));

    long nowEpoch = OffsetDateTime.now().toEpochSecond();

    stubFor(
        get(urlPathEqualTo("/questions/12345"))
            .withQueryParam("site", equalTo("stackoverflow"))
            .willReturn(
                okJson(
                    """
                    {
                      "items": [
                        {
                          "title": "How to use Spring Boot?",
                          "last_activity_date": %d,
                          "owner": { "display_name": "John Doe" }
                        }
                      ]
                    }
                    """
                        .formatted(nowEpoch))));

    stubFor(
        get(urlPathEqualTo("/questions/12345/answers"))
            .withQueryParam("site", equalTo("stackoverflow"))
            .willReturn(
                okJson(
                    """
                    {
                      "items": [
                        {
                          "creation_date": %d,
                          "body": "test",
                          "owner": { "display_name": "John Doe" }
                        }
                      ]
                    }
                    """
                        .formatted(nowEpoch))));

    scheduler.update();

    verify(httpSender, timeout(5000))
        .sendNotification(eq(soUrl), argThat(msg -> msg.contains("StackOverflow")), anyList());
  }

  @Test
  @DisplayName("Должен обрезать длинное описание GitHub")
  void shouldDetectGitHubIssueAndTruncateDescription() {
    long chatId = 44L;
    URI githubUrl = URI.create("https://github.com/owner/long-repo");
    repository.registerChat(chatId);
    repository.addLink(chatId, githubUrl, List.of());
    repository.updateLastCheckTime(githubUrl, OffsetDateTime.now().minusDays(1));

    String longDesc = "Описание ".repeat(50);
    String nowIso = OffsetDateTime.now().withNano(0).toString();

    stubFor(
        get(urlEqualTo("/repos/owner/long-repo"))
            .willReturn(
                okJson(
                    """
                    {
                      "name": "long-repo",
                      "updated_at": "%s",
                      "description": "%s",
                      "owner": { "login": "mariya_dev" }
                    }
                    """
                        .formatted(nowIso, longDesc))));

    scheduler.update();

    verify(httpSender, timeout(5000))
        .sendNotification(eq(githubUrl), argThat(msg -> msg.contains("...")), anyList());
  }
}
