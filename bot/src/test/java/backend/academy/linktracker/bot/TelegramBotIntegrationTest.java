package backend.academy.linktracker.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.instancio.Select.field;

import backend.academy.linktracker.bot.service.BotMessageProcessor;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import org.instancio.Instancio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
class TelegramBotIntegrationTest {

    @Autowired
    private BotMessageProcessor botMessageProcessor;

    @Test
    @DisplayName("FR 1.1: Ответ на /start")
    void shouldReturnWelcomeMessageOnStartCommand() {
        long chatId = 12345L;
        Update update = createUpdate("/start", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
                .withRequestBody(containing("chat_id=" + chatId))
                .withRequestBody(containing("text=")));
    }

    @Test
    @DisplayName("FR 1.2: Ответ на /help")
    void shouldReturnHelpMessageOnHelpCommand() {
        long chatId = 54321L;
        Update update = createUpdate("/help", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
                .withRequestBody(containing("chat_id=" + chatId))
                .withRequestBody(containing("text=")));
    }

    @Test
    @DisplayName("FR 2: Неизвестная команда")
    void shouldReturnErrorMessageOnUnknownCommand() {
        long chatId = 999L;
        Update update = createUpdate("/unknown", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
                .withRequestBody(containing("chat_id=" + chatId))
                .withRequestBody(containing("text=")));
    }

    private Update createUpdate(String text, long chatId) {
        Chat mockChat = Instancio.of(Chat.class).set(field(Chat::id), chatId).create();

        Message mockMessage = Instancio.of(Message.class)
                .set(field(Message::text), text)
                .set(field(Message::chat), mockChat)
                .create();

        return Instancio.of(Update.class)
                .set(field(Update::message), mockMessage)
                .create();
    }
}
