package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements Command {
    private final List<Command> commands;

    // Используем конструктор для инъекции всех бинов, реализующих Command
    public HelpCommand(List<Command> commands) {
        this.commands = commands;
    }

    @Override
    public String command() {
        return "/help";
    }

    @Override
    public String description() {
        return "Показать список доступных команд";
    }

    @Override
    public SendMessage handle(Update update) {
        String message = "Доступные команды:\n"
                + commands.stream()
                        .map(c -> c.command() + " — " + c.description())
                        .collect(Collectors.joining("\n"));

        return new SendMessage(update.message().chat().id(), message);
    }
}
