package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class StartCommand implements Command {
    @Override
    public String command() { return "/start"; }

    @Override
    public String description() { return "Зарегистрировать пользователя"; }

    @Override
    public SendMessage handle(Update update) {
        return new SendMessage(update.message().chat().id(),
            "Привет! Я LinkTracker. Я помогу тебе следить за обновлениями страниц. " +
                "Используй /help для просмотра списка команд.");
    }
}

