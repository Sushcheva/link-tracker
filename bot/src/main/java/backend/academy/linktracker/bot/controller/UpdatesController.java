package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UpdatesController {

  private final TelegramBot telegramBot;

  @PostMapping("/updates")
  public void postUpdate(@Valid @RequestBody LinkUpdate update) {
    update
        .getTgChatIds()
        .forEach(
            chatId -> {
              telegramBot.execute(
                  new SendMessage(
                      chatId,
                      "🔔 Обновление по ссылке: "
                          + update.getUrl()
                          + "\n"
                          + update.getDescription()));
            });
  }
}
