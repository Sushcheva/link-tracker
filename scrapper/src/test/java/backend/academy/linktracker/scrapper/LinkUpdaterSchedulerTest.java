package backend.academy.linktracker.scrapper;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.LinkUpdaterScheduler;
import backend.academy.linktracker.scrapper.service.sender.MessageSender;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WireMockTest(httpPort = 8089)
@TestPropertySource(properties = {"app.scheduler.enable=true", "app.scheduler.interval=1d"})
class LinkUpdaterSchedulerTest extends IntegrationTest {

  @Autowired private LinkUpdaterScheduler scheduler;

  @Autowired private LinkRepository repository;

  @MockitoBean private MessageSender messageSender;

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

    verify(messageSender, timeout(5000))
        .sendNotification(
            eq(githubUrl),
            argThat(msg -> msg.contains("GitHub Update") || msg.contains("Репозиторий")),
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

    String nowIso = OffsetDateTime.now().withNano(0).toString();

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
                      "last_activity_date": "%s",
                      "owner": { "display_name": "John Doe" }
                    }
                  ]
                }
                """
                        .formatted(nowIso))));

    stubFor(
        get(urlPathEqualTo("/questions/12345/answers"))
            .withQueryParam("site", equalTo("stackoverflow"))
            .willReturn(
                okJson(
                    """
                {
                  "items": [
                    {
                      "creation_date": "%s",
                      "body": "<p>This is a test answer body</p>",
                      "owner": { "display_name": "John Doe" }
                    }
                  ]
                }
                """
                        .formatted(nowIso))));

    scheduler.update();

    verify(messageSender, timeout(5000))
        .sendNotification(
            eq(soUrl),
            argThat(msg -> msg.contains("StackOverflow") && msg.contains("John Doe")),
            anyList());
  }

  @Test
  @DisplayName("Должен обрезать длинное описание GitHub")
  void shouldDetectGitHubIssueAndTruncateDescription() {
    long chatId = 44L;
    URI githubUrl = URI.create("https://github.com/owner/long-repo");
    repository.registerChat(chatId);
    repository.addLink(chatId, githubUrl, List.of());
    repository.updateLastCheckTime(githubUrl, OffsetDateTime.now().minusDays(1));

    String longDesc = "Описание, которое точно длиннее двухсот символов. ".repeat(10);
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

    verify(messageSender, timeout(5000))
        .sendNotification(
            eq(githubUrl),
            argThat(msg -> msg.contains("mariya_dev") && msg.contains("...")),
            anyList());
  }
}
