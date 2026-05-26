package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class UpdateGroupingService {

  private final AiAgentProperties properties;
  private final PrioritizationService prioritizationService;

  private final Map<Long, List<TaskAccumulator>> glassRoom = new ConcurrentHashMap<>();
  private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

  public UpdateGroupingService(
      AiAgentProperties properties, PrioritizationService prioritizationService) {
    this.properties = properties;
    this.prioritizationService = prioritizationService;
  }

  public void addEvent(LinkUpdateEvent event, Consumer<LinkUpdateEvent> flushCallback) {
    String text = event.getDescription().toString();
    String priority = prioritizationService.evaluatePriority(text);
    String author = event.getAuthor() != null ? event.getAuthor().toString() : null;

    List<Long> chatIds = event.getTgChatIds();
    if (chatIds == null || chatIds.isEmpty()) {
      return;
    }

    for (Long chatId : chatIds) {
      TaskAccumulator accumulator =
          new TaskAccumulator(event.getId(), event.getUrl().toString(), text, priority, author);

      boolean isFirstElement = false;
      synchronized (glassRoom) {
        List<TaskAccumulator> list = glassRoom.computeIfAbsent(chatId, k -> new ArrayList<>());
        if (list.isEmpty()) {
          isFirstElement = true;
        }
        list.add(accumulator);
      }

      if (isFirstElement) {
        scheduler.schedule(
            () -> flushWindow(chatId, flushCallback),
            properties.getGrouping().getWindowMs(),
            TimeUnit.MILLISECONDS);
      }
    }
  }

  private void flushWindow(Long chatId, Consumer<LinkUpdateEvent> flushCallback) {
    List<TaskAccumulator> tasks;
    synchronized (glassRoom) {
      tasks = glassRoom.remove(chatId);
    }

    if (tasks == null || tasks.isEmpty()) {
      return;
    }
    if (tasks.size() == 1) {
      TaskAccumulator single = tasks.get(0);
      LinkUpdateEvent outEvent =
          createBaseEvent(
              single.id, single.url, single.text, List.of(chatId), single.author, single.priority);
      log.info(
          "Отправка одиночного сообщения для чата {} с приоритетом {}", chatId, single.priority);
      flushCallback.accept(outEvent);
      return;
    }

    StringBuilder builder = new StringBuilder("Группированное обновление:\n");
    String topPriority = "LOW";
    String finalUrl = tasks.get(0).url;
    long finalId = tasks.get(0).id;
    String finalAuthor = tasks.get(0).author;

    for (int i = 0; i < tasks.size(); i++) {
      TaskAccumulator t = tasks.get(i);
      builder.append(i + 1).append(". ").append(t.text).append("\n");
      topPriority = prioritizationService.maxPriority(topPriority, t.priority);
    }

    log.info(
        "Окно закрыто для чата {}. Сгруппировано {} сообщений. Итоговый приоритет: {}",
        chatId,
        tasks.size(),
        topPriority);

    LinkUpdateEvent groupedEvent =
        createBaseEvent(
            finalId,
            finalUrl,
            builder.toString().trim(),
            List.of(chatId),
            finalAuthor,
            topPriority);
    flushCallback.accept(groupedEvent);
  }

  private LinkUpdateEvent createBaseEvent(
      long id, String url, String desc, List<Long> chatIds, String author, String priority) {
    return LinkUpdateEvent.newBuilder()
        .setId(id)
        .setUrl(url)
        .setDescription(desc)
        .setTgChatIds(chatIds)
        .setAuthor(author)
        .setPriority(priority)
        .build();
  }

  private static class TaskAccumulator {
    long id;
    String url;
    String text;
    String priority;
    String author;

    TaskAccumulator(long id, String url, String text, String priority, String author) {
      this.id = id;
      this.url = url;
      this.text = text;
      this.priority = priority;
      this.author = author;
    }
  }
}
