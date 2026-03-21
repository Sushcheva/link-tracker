package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.service.UserContextService;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UntrackCommand implements Command {
  private final UserContextService contextService;
  private final ScrapperClient scrapperClient;

  @Override
  public String command() {
    return "/untrack";
  }

  @Override
  public String description() {
    return "Перестать отслеживать ссылку";
  }

  @Override
  public boolean canProcessState(UserState state) {
    return state == UserState.WAITING_FOR_UNTRACK;
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    String text = update.message().text();

    if (contextService.getState(chatId) == UserState.DEFAULT || text.equals(command())) {
      contextService.setState(chatId, UserState.WAITING_FOR_UNTRACK);
      return new SendMessage(chatId, "Введите URL ссылки, которую нужно удалить:");
    }

    try {
      RemoveLinkRequest request = new RemoveLinkRequest().link(URI.create(text.trim()));
      scrapperClient.removeLink(chatId, request);

      contextService.setState(chatId, UserState.DEFAULT);
      return new SendMessage(chatId, "🗑 Ссылка удалена из отслеживания.");
    } catch (Exception e) {
      contextService.setState(chatId, UserState.DEFAULT);
      return new SendMessage(chatId, "❌ Ошибка при удалении. Проверьте правильность URL.");
    }
  }
}
