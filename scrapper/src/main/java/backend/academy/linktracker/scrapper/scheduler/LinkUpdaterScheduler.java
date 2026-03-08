package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import backend.academy.linktracker.scrapper.repository.InMemoryLinkRepository;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdaterScheduler {

  private final InMemoryLinkRepository repository;
  private final GitHubClient gitHubClient;
  private final StackOverflowClient stackOverflowClient;

  private static final Pattern GITHUB_PATTERN = Pattern.compile("github\\.com/([^/]+)/([^/]+)");
  private static final Pattern SO_PATTERN = Pattern.compile("stackoverflow\\.com/questions/(\\d+)");

  @Scheduled(fixedDelayString = "${app.scheduler.interval}")
  public void update() {
    log.info("Начало проверки обновлений по расписанию...");

    repository
        .getAllLinksWithLastUpdate()
        .forEach(
            (uri, lastCheck) -> {
              String host = uri.getHost();
              if (host == null) return;

              if (host.contains("github.com")) {
                processGitHub(uri, lastCheck);
              } else if (host.contains("stackoverflow.com")) {
                processStackOverflow(uri, lastCheck);
              }
            });

    log.info("Проверка завершена.");
  }

  private void processGitHub(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = GITHUB_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      String owner = matcher.group(1);
      String repo = matcher.group(2);

      try {
        var response = gitHubClient.fetchRepository(owner, repo);
        if (response.updatedAt().isAfter(lastCheck)) {
          sendUpdate(uri, "Обнаружено обновление в репозитории GitHub!");
          repository.updateLastCheckTime(uri, response.updatedAt());
        }
      } catch (Exception e) {
        log.error("Ошибка при проверке GitHub для {}: {}", uri, e.getMessage());
      }
    }
  }

  private void processStackOverflow(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = SO_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      long questionId = Long.parseLong(matcher.group(1));

      try {
        var response = stackOverflowClient.fetchQuestion(questionId);
        if (response.items() != null && !response.items().isEmpty()) {
          OffsetDateTime lastActivity = response.items().get(0).lastActivityDate();
          if (lastActivity.isAfter(lastCheck)) {
            sendUpdate(uri, "Обнаружена новая активность в вопросе StackOverflow!");
            repository.updateLastCheckTime(uri, lastActivity);
          }
        }
      } catch (Exception e) {
        log.error("Ошибка при проверке StackOverflow для {}: {}", uri, e.getMessage());
      }
    }
  }

  private final BotClient botClient;

  private void sendUpdate(URI uri, String message) {
    List<Long> chatIds = repository.getChatsByLink(uri);

    LinkUpdate update =
        new LinkUpdate()
            .id(System.currentTimeMillis())
            .url(uri)
            .description(message)
            .tgChatIds(chatIds);

    try {
      botClient.sendUpdate(update);
      log.info("Уведомление об обновлении {} успешно отправлено боту", uri);
    } catch (Exception e) {
      log.error("Не удалось отправить уведомление боту: {}", e.getMessage());
    }
  }
}
