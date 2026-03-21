package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import backend.academy.linktracker.bot.service.UserContextService;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackCommand implements Command {
  private final UserContextService contextService;
  private final ScrapperClient scrapperClient;
  private final TelegramProperties properties;

  @Override
  public String command() {
    return "/track";
  }

  @Override
  public String description() {
    return "Начать отслеживание ссылки";
  }

  @Override
  public boolean canProcessState(UserState state) {
    return state == UserState.WAITING_FOR_LINK || state == UserState.WAITING_FOR_TAGS;
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    UserState state = contextService.getState(chatId);
    String text = update.message().text();

    if (state == UserState.DEFAULT || text.equals(command())) {
      contextService.setState(chatId, UserState.WAITING_FOR_LINK);
      return new SendMessage(
          chatId, "Пришлите ссылку для отслеживания (GitHub или StackOverflow):");
    }

    if (state == UserState.WAITING_FOR_LINK) {
      return handleLinkInput(chatId, text);
    }

    return handleTagsInput(chatId, text);
  }

  private SendMessage handleLinkInput(long chatId, String text) {
    try {
      URI uri = URI.create(text.trim());
      String host = uri.getHost();

      boolean isValid =
          host != null && properties.getSupportedHosts().stream().anyMatch(host::contains);

      if (!isValid) {
        return new SendMessage(
            chatId, "⚠ Ошибка: этот хост не поддерживается. Попробуйте другую ссылку.");
      }

      contextService.setTempLink(chatId, text.trim());
      contextService.setState(chatId, UserState.WAITING_FOR_TAGS);
      return new SendMessage(
          chatId, "Ссылка принята! Теперь введите теги через запятую или напишите 'нет':");
    } catch (Exception e) {
      return new SendMessage(chatId, "❌ Некорректный URL. Попробуйте еще раз.");
    }
  }

  private SendMessage handleTagsInput(long chatId, String text) {
    String link = contextService.getTempLink(chatId);
    List<String> tags = text.equalsIgnoreCase("нет") ? List.of() : List.of(text.split("\\s*,\\s*"));

    try {
      AddLinkRequest request = new AddLinkRequest().link(URI.create(link)).tags(tags);

      scrapperClient.addLink(chatId, request);

      contextService.setState(chatId, UserState.DEFAULT);
      return new SendMessage(chatId, "✅ Ссылка успешно добавлена в список отслеживания!");
    } catch (Exception e) {
      contextService.setState(chatId, UserState.DEFAULT);
      return new SendMessage(chatId, "❌ Ошибка при сохранении: " + e.getMessage());
    }
  }
}
