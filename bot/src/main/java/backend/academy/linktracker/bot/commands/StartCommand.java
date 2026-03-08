package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StartCommand implements Command {
  private final ScrapperClient scrapperClient;

  @Override
  public String command() {
    return "/start";
  }

  @Override
  public String description() {
    return "Зарегистрировать пользователя";
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    try {
      scrapperClient.registerChat(chatId);
      return new SendMessage(
          chatId,
          "Добро пожаловать! Вы успешно зарегистрированы. Используйте /help для списка команд.");
    } catch (Exception e) {
      return new SendMessage(chatId, "Произошла ошибка при регистрации. Попробуйте позже.");
    }
  }
}
