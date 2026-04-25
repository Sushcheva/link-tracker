package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.checker.LinkUpdateChecker;
import backend.academy.linktracker.scrapper.service.sender.MessageSender;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scheduler", name = "enable", havingValue = "true")
public class LinkUpdaterScheduler {
  private final LinkRepository repository;
  private final List<LinkUpdateChecker> checkers;
  private final MessageSender messageSender;
  private final SchedulerProperties props;

  private ExecutorService executor;

  @PostConstruct
  public void init() {
    this.executor = Executors.newFixedThreadPool(props.getThreads());
  }

  @Scheduled(fixedDelayString = "${app.scheduler.interval}")
  public void update() {
    log.info("🚀 Начало пакетной параллельной проверки...");

    List<URI> failedLinks = new java.util.concurrent.CopyOnWriteArrayList<>();
    // Начинаем с 0 страницы и добавляем сортировку по ID (критично для Postgres!)
    Pageable pageable = PageRequest.of(0, props.getBatchSize(), Sort.by("id"));
    boolean hasMore = true;

    while (hasMore) {
      var linksPage = repository.getAllLinksWithLastUpdate(pageable);

      if (linksPage.isEmpty()) break;

      var futures =
          linksPage.getContent().stream()
              .map(
                  entry ->
                      CompletableFuture.runAsync(
                          () -> {
                            try {
                              processSingleLink(entry.getKey(), entry.getValue());
                            } catch (Exception e) {
                              log.error("❌ Ошибка при обработке ссылки: {}", entry.getKey(), e);
                              failedLinks.add(entry.getKey());
                            }
                          },
                          executor))
              .toList();

      CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

      hasMore = linksPage.hasNext();
      // Используем метод next() для получения параметров следующей страницы
      pageable = pageable.next();
    }

    // Логика отчета об ошибках остается прежней
    if (!failedLinks.isEmpty()) {
      String report =
          "⚠️ Ссылки, которые не удалось обработать:\n"
              + failedLinks.stream().map(URI::toString).collect(Collectors.joining("\n"));
      log.warn(report);
    }

    log.info("✅ Проверка всех ссылок завершена.");
  }

  private void processSingleLink(URI uri, OffsetDateTime lastCheck) {
    checkers.stream()
        .filter(checker -> checker.supports(uri))
        .findFirst()
        .ifPresent(
            checker -> {
              try {
                checker
                    .check(uri, lastCheck)
                    .ifPresent(result -> sendUpdate(uri, result.message(), result.updatedAt()));
              } catch (Exception e) {
                log.error("❌ Ошибка при обработке {}: {}", uri, e.getMessage());
              }
            });
  }

  private void sendUpdate(URI uri, String message, OffsetDateTime newCheckTime) {
    List<Long> chatIds = repository.getChatsByLink(uri);
    if (chatIds.isEmpty()) return;

    try {
      messageSender.sendNotification(uri, message, chatIds);
      repository.updateLastCheckTime(uri, newCheckTime);
    } catch (Exception e) {
      log.error("⚠️ Не удалось отправить уведомление для {}: {}", uri, e.getMessage());
    }
  }

  @PreDestroy
  public void shutdown() {
    if (executor != null) {
      executor.shutdown();
    }
  }
}
