package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.checker.LinkUpdateChecker;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdaterScheduler {
  private final LinkRepository repository;
  private final List<LinkUpdateChecker> checkers;
  private final BotClient botClient;
    private static final Logger log = LoggerFactory.getLogger(LinkUpdaterScheduler.class);

  @Scheduled(fixedDelayString = "${app.scheduler.interval}")
  public void update() {
    log.info("Начало проверки обновлений...");

    repository
        .getAllLinksWithLastUpdate()
        .forEach(
            (uri, lastCheck) -> {
              checkers.stream()
                  .filter(checker -> checker.supports(uri))
                  .findFirst()
                  .ifPresent(
                      checker -> {
                        OffsetDateTime newUpdate = checker.check(uri, lastCheck);
                        if (newUpdate != null) {
                          sendUpdate(uri, "Обнаружено обновление!");
                          repository.updateLastCheckTime(uri, newUpdate);
                        }
                      });
            });
  }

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
