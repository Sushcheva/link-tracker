package backend.academy.linktracker.bot;

import backend.academy.linktracker.bot.service.BotMessageProcessor;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.wiremock.spring.EnableWireMock;

// Эти импорты критически важны:
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.instancio.Select.field;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnableWireMock
class TelegramBotIntegrationTest {

    @Autowired
    private BotMessageProcessor botMessageProcessor;

    @BeforeEach
    void setup() {
        reset();
        stubFor(post(urlMatching("/bot[^/]+/sendMessage"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .withBody("{\"ok\": true}")));
    }

    @Test
    @DisplayName("FR 1.1: Ответ на /start")
    void shouldReturnWelcomeMessageOnStartCommand() {
        long chatId = 12345L;
        Update update = createUpdate("/start", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
            .withRequestBody(matchingJsonPath("$.chat_id", equalTo(String.valueOf(chatId))))
            .withRequestBody(matchingJsonPath("$.text", matching(".*(Привет|Добро пожаловать).*"))));
    }

    @Test
    @DisplayName("FR 1.2: Ответ на /help")
    void shouldReturnHelpMessageOnHelpCommand() {
        long chatId = 54321L;
        Update update = createUpdate("/help", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
            .withRequestBody(matchingJsonPath("$.chat_id", equalTo(String.valueOf(chatId))))
            .withRequestBody(matchingJsonPath("$.text", matching(".*(/start|/help).*"))));
    }

    @Test
    @DisplayName("FR 2: Неизвестная команда")
    void shouldReturnErrorMessageOnUnknownCommand() {
        long chatId = 999L;
        Update update = createUpdate("/unknown", chatId);

        botMessageProcessor.processUpdate(update);

        verify(postRequestedFor(urlMatching("/bot.*/sendMessage"))
            .withRequestBody(matchingJsonPath("$.chat_id", equalTo(String.valueOf(chatId))))
            .withRequestBody(matchingJsonPath("$.text", matching(".*Неизвестная команда.*"))));
    }

    private Update createUpdate(String text, long chatId) {

        Chat mockChat = Instancio.of(Chat.class)
            .set(field("id"), chatId)
            .create();

        Message mockMessage = Instancio.of(Message.class)
            .set(field("text"), text)
            .set(field("chat"), mockChat)
            .create();

        return Instancio.of(Update.class)
            .set(field("message"), mockMessage)
            .create();
    }
}
