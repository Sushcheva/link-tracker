package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

  private final TelegramBot telegramBot;

  public void sendNotification(LinkUpdateEvent event) {
    if (event.getTgChatIds() == null || event.getTgChatIds().isEmpty()) {
      log.warn("⚠️ Получено обновление без списка чатов: {}", event.getUrl());
      return;
    }

    String priorityLabel = "";
    if (event.getPriority() != null) {
      switch (event.getPriority().toString().toUpperCase()) {
        case "HIGH" -> priorityLabel = " 🔥 [КРИТИЧЕСКИЙ ПРИОРИТЕТ]";
        case "LOW" -> priorityLabel = " 💤 [Низкий приоритет]";
        default -> priorityLabel = " ⚡ [Средний приоритет]";
      }
    }

    final String finalPriorityLabel = priorityLabel;

    event
        .getTgChatIds()
        .forEach(
            chatId -> {
              String messageText =
                  String.format(
                      "🔔 **Обновление по ссылке:** %s%s\n\n%s",
                      event.getUrl(), finalPriorityLabel, event.getDescription());

              telegramBot.execute(new SendMessage(chatId, messageText));
            });
  }
}
