package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.service.UserContextService;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.springframework.stereotype.Component;

@Component
public class TrackCommand implements Command {
  private final UserContextService contextService;

  public TrackCommand(UserContextService contextService) {
    this.contextService = contextService;
  }

  @Override
  public String command() {
    return "/track";
  }

  @Override
  public String description() {
    return "Начать отслеживание ссылки";
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    contextService.setState(chatId, UserState.WAITING_FOR_LINK);
    return new SendMessage(chatId, "Пожалуйста, введите ссылку, которую хотите отследить:");
  }
}
