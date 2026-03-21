package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.model.UserState;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;

public interface Command {
  String command();

  String description();

  SendMessage handle(Update update);

  default boolean supports(Update update) {
    return update.message() != null
        && update.message().text() != null
        && update.message().text().trim().startsWith(command());
  }

  default boolean canProcessState(UserState state) {
    return false;
  }
}
