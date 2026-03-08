package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.service.UserContextService;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UntrackCommand implements Command {

  private final UserContextService contextService;

  @Override
  public String command() {
    return "/untrack";
  }

  @Override
  public String description() {
    return "Перестать отслеживать ссылку";
  }

  @Override
  public boolean supports(Update update) {
    return update.message() != null && command().equals(update.message().text());
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    contextService.setState(chatId, UserState.WAITING_FOR_UNTRACK);
    return new SendMessage(
        chatId, "Введите URL ссылки, которую вы хотите удалить из отслеживания:");
  }
}
