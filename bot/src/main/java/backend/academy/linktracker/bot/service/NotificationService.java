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

        event.getTgChatIds().forEach(chatId -> {
            String messageText = String.format(
                "🔔 Обновление по ссылке: %s\n%s",
                event.getUrl(),
                event.getDescription()
            );

            telegramBot.execute(new SendMessage(chatId, messageText));
        });
    }
}
