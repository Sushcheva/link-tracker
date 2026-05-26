package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.model.UserState;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy; // Добавили импорт
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BotMessageProcessor {

  private final TelegramBot bot;
  private final List<Command> commands;
  private final UserContextService contextService;
  private final ScrapperClient scrapperClient;

  @PostConstruct
  public void start() {
    try {
      setupMenu();
    } catch (Exception e) {
      log.error("Failed to setup bot menu: {}", e.getMessage());
    }

    bot.setUpdatesListener(
        updates -> {
          updates.forEach(this::processUpdate);
          return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });
  }

  @PreDestroy
  public void stop() {
    if (bot != null) {
      log.info("Stopping Telegram Bot updates listener gracefully...");
      bot.removeGetUpdatesListener();
    }
  }

  public void processUpdate(Update update) {
    if (update.message() == null || update.message().text() == null) return;

    long chatId = update.message().chat().id();
    UserState state = contextService.getState(chatId);

    Command targetCommand =
        commands.stream()
            .filter(c -> c.supports(update) || c.canProcessState(state))
            .findFirst()
            .orElse(null);

    if (targetCommand != null) {
      bot.execute(targetCommand.handle(update));
    } else {
      bot.execute(new SendMessage(chatId, "Неизвестная команда."));
    }
  }

  private void setupMenu() {
    BotCommand[] botCommands =
        commands.stream()
            .map(c -> new BotCommand(c.command(), c.description()))
            .toArray(BotCommand[]::new);

    bot.execute(new SetMyCommands(botCommands));
  }
}
