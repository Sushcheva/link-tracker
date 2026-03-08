package backend.academy.linktracker.bot.service;

import static backend.academy.linktracker.bot.model.UserState.*;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.commands.Command;
import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import java.net.URI;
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

  public void processUpdate(Update update) {

    if (update.message() == null || update.message().text() == null) return;
    if ((update.message().text()).equalsIgnoreCase("/cancel")) {
      contextService.reset(update.message().chat().id());
      bot.execute(new SendMessage(update.message().chat().id(), "❌ Диалог отменен."));
      return;
    }
    long chatId = update.message().chat().id();
    String text = update.message().text();
    UserState state = contextService.getState(chatId);

    log.info("Processing update: chatId={}, state={}, text={}", chatId, state, text);

    Command targetCommand =
        commands.stream().filter(c -> c.supports(update)).findFirst().orElse(null);

    if (targetCommand != null) {
      bot.execute(targetCommand.handle(update));
      return;
    }

    handleStatefulMessage(update, chatId, state);
  }

  private void handleStatefulMessage(Update update, long chatId, UserState state) {
    String text = update.message().text();

    switch (state) {
      case WAITING_FOR_LINK -> {
        String potentialLink = update.message().text().trim();
        try {
          URI uri = java.net.URI.create(potentialLink);
          String host = uri.getHost();

          boolean isValidHost =
              host != null && (host.contains("github.com") || host.contains("stackoverflow.com"));

          if (!isValidHost) {
            bot.execute(
                new SendMessage(chatId, "⚠ Ошибка: поддерживаются только GitHub и StackOverflow."));
            return;
          }

          contextService.setTempLink(chatId, potentialLink);
          contextService.setState(chatId, UserState.WAITING_FOR_TAGS);
          bot.execute(
              new SendMessage(
                  chatId,
                  "✅ Ссылка принята. Теперь введите теги через запятую или напишите 'нет'."));
        } catch (Exception e) {
          bot.execute(new SendMessage(chatId, "❌ Это не похоже на валидную ссылку."));
        }
      }
      case WAITING_FOR_TAGS -> {
        String link = contextService.getTempLink(chatId);
        List<String> tags =
            text.equalsIgnoreCase("нет") ? List.of() : List.of(text.split("\\s*,\\s*"));

        try {
          AddLinkRequest request = new AddLinkRequest().link(java.net.URI.create(link)).tags(tags);

          scrapperClient.addLink(chatId, request);

          bot.execute(new SendMessage(chatId, "✅ Ссылка успешно добавлена в отслеживание!"));
        } catch (Exception e) {
          log.error("Ошибка при добавлении ссылки: {}", e.getMessage());
          bot.execute(
              new SendMessage(
                  chatId, "❌ Не удалось добавить ссылку. Проверьте формат или попробуйте позже."));
        } finally {
          contextService.reset(chatId);
        }
      }
      case WAITING_FOR_UNTRACK -> {
        try {
          RemoveLinkRequest request = new RemoveLinkRequest().link(java.net.URI.create(text));
          scrapperClient.removeLink(chatId, request);

          bot.execute(new SendMessage(chatId, "🗑 Ссылка удалена из вашего списка."));
        } catch (Exception e) {
          bot.execute(
              new SendMessage(
                  chatId, "❌ Ошибка: ссылка не найдена в вашем списке или неверный формат."));
        } finally {
          contextService.reset(chatId);
        }
      }
      default -> sendUnknownCommandMessage(chatId);
    }
  }

  private void sendUnknownCommandMessage(long chatId) {
    bot.execute(new SendMessage(chatId, "Неизвестная команда. Введите /help для списка команд."));
  }

  private void setupMenu() {
    BotCommand[] botCommands =
        commands.stream()
            .map(c -> new BotCommand(c.command(), c.description()))
            .toArray(BotCommand[]::new);

    bot.execute(new SetMyCommands(botCommands));
  }
}
