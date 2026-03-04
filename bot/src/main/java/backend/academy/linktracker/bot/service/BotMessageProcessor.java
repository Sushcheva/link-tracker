package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.commands.Command;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BotMessageProcessor {

    private final TelegramBot bot;
    private final List<Command> commands;

    @PostConstruct
    public void start() {
        try {
            setupMenu();
        } catch (Exception e) {
            log.error("Failed to setup bot menu: {}", e.getMessage());
        }

        bot.setUpdatesListener(updates -> {
            updates.forEach(this::processUpdate);
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });
    }

    public void processUpdate(Update update) {
        if (update.message() == null || update.message().text() == null) {
            return;
        }

        long chatId = update.message().chat().id();
        String text = update.message().text();

        log.info("Processing update from chat_id={}, text={}", chatId, text);

        Command targetCommand =
                commands.stream().filter(c -> c.supports(update)).findFirst().orElse(null);

        if (targetCommand != null) {
            bot.execute(targetCommand.handle(update));
        } else {
            sendUnknownCommandMessage(chatId);
        }
    }

    private void setupMenu() {
        BotCommand[] botCommands = commands.stream()
                .map(c -> new BotCommand(c.command(), c.description()))
                .toArray(BotCommand[]::new);

        bot.execute(new SetMyCommands(botCommands));
    }

    private void sendUnknownCommandMessage(long chatId) {
        bot.execute(new SendMessage(
                chatId, "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд."));
    }
}
