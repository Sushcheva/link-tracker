package backend.academy.linktracker.bot.commands;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationContext;
// Добавь импорт
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements Command {

    private final ApplicationContext context;

    public HelpCommand(ApplicationContext context) {
        this.context = context;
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
        var allCommands = context.getBeansOfType(Command.class).values();

        String message = "Доступные команды:\n"
                + allCommands.stream()
                        .map(c -> c.command() + " — " + c.description())
                        .collect(Collectors.joining("\n"));

        return new SendMessage(update.message().chat().id(), message);
    }
}
