package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.checker.LinkUpdateChecker;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scheduler", name = "enable", havingValue = "true")
public class LinkUpdaterScheduler {
  private final LinkRepository repository;
  private final List<LinkUpdateChecker> checkers;
  private final BotClient botClient;

  private static final int PAGE_SIZE = 1000;

  @Scheduled(fixedDelayString = "${app.scheduler.interval}")
  public void update() {
    log.info("Начало проверки обновлений...");
    int pageNum = 0;
    boolean hasMore = true;
    while (hasMore) {
      var pageable = org.springframework.data.domain.PageRequest.of(pageNum, PAGE_SIZE);
      var linksPage = repository.getAllLinksWithLastUpdate(pageable);
      if (linksPage.isEmpty()) {
        hasMore = false;
      } else {
        Map<URI, OffsetDateTime> batch =
            linksPage.getContent().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        processBatch(batch);
        hasMore = linksPage.hasNext();
        pageNum++;
      }
    }

    log.info("Проверка обновлений завершена.");
  }

  private void processBatch(Map<URI, OffsetDateTime> batch) {
    batch.forEach(
        (uri, lastCheck) -> {
          checkers.stream()
              .filter(checker -> checker.supports(uri))
              .findFirst()
              .ifPresent(
                  checker -> {
                    try {
                      OffsetDateTime newUpdate = checker.check(uri, lastCheck);
                      if (newUpdate != null) {
                        sendUpdate(uri, "Обнаружено обновление!");
                        repository.updateLastCheckTime(uri, newUpdate);
                      }
                    } catch (Exception e) {
                      log.error("Ошибка при проверке ссылки {}: {}", uri, e.getMessage());
                    }
                  });
        });
  }

  private void sendUpdate(URI uri, String message) {
    List<Long> chatIds = repository.getChatsByLink(uri);
    if (chatIds.isEmpty()) return;

    LinkUpdate update =
        new LinkUpdate()
            .id(System.currentTimeMillis())
            .url(uri)
            .description(message)
            .tgChatIds(chatIds);

    try {
      botClient.sendUpdate(update);
      log.info("Уведомление об обновлении {} отправлено {} чатам", uri, chatIds.size());
    } catch (Exception e) {
      log.error("Ошибка отправки боту для {}: {}", uri, e.getMessage());
    }
  }
}
