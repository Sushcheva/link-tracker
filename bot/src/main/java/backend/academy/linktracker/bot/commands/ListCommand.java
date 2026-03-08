package backend.academy.linktracker.bot.commands;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListCommand implements Command {
  private final ScrapperClient scrapperClient;

  @Override
  public String command() {
    return "/list";
  }

  @Override
  public String description() {
    return "Показать список отслеживаемых ссылок";
  }

  @Override
  public SendMessage handle(Update update) {
    long chatId = update.message().chat().id();
    try {
      var response = scrapperClient.getLinks(chatId);
      var links = response.getLinks(); // Достаем список

      if (links == null || links.isEmpty()) {
        return new SendMessage(chatId, "Вы пока не отслеживаете ни одной ссылки.");
      }

      String[] parts = update.message().text().split("\\s+");
      String filterTag = parts.length > 1 ? parts[1] : null;

      if (filterTag != null) {
        links =
            links.stream()
                .filter(l -> l.getTags() != null && l.getTags().contains(filterTag))
                .toList();
      }

      if (links.isEmpty()) {
        return new SendMessage(chatId, "У вас нет ссылок с тегом: " + filterTag);
      }

      StringBuilder sb =
          new StringBuilder(
              "Ваши подписки" + (filterTag != null ? " (фильтр: " + filterTag + "):" : ":") + "\n");
      links.forEach(l -> sb.append("🔹 ").append(l.getUrl()).append("\n"));
      return new SendMessage(chatId, sb.toString());

    } catch (Exception e) {
      return new SendMessage(chatId, "❌ Ошибка при получении списка: " + e.getMessage());
    }
  }
}
