package backend.academy.linktracker.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.instancio.Select.field;

import backend.academy.linktracker.bot.service.BotMessageProcessor;
import backend.academy.linktracker.bot.service.ScrapperQueueConsumer;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest(
    properties = {
      "app.external-api.scrapper-url=http://localhost:${wiremock.server.port}",
      "app.external-api.bot-url=http://localhost:${wiremock.server.port}",
      "spring.kafka.listener.auto-startup=false",
      "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
    })
@ActiveProfiles("test")
@EnableWireMock
class TelegramBotIntegrationTest {

  @Autowired private BotMessageProcessor botMessageProcessor;

  @MockitoBean private ScrapperQueueConsumer scrapperQueueConsumer;

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("app.scrapper-url", () -> "http://localhost:${wiremock.server.port}");
    registry.add("app.telegram.url", () -> "http://localhost:${wiremock.server.port}/");
  }

  @BeforeEach
  void setUp() {
    reset();
    stubFor(
        post(urlMatching(".*/sendMessage")).willReturn(okJson("{\"ok\": true, \"result\": {}}")));
    stubFor(get(urlPathEqualTo("/links")).willReturn(okJson("{\"links\": [], \"size\": 0}")));
    stubFor(
        post(urlPathEqualTo("/links"))
            .willReturn(
                okJson(
                    """
            {
              "id": 1,
              "url": "https://github.com/user/repo",
              "tags": []
            }
            """)));

    stubFor(post(urlPathMatching("/tg-chat/.*")).willReturn(ok()));
  }

  @Test
  @DisplayName("FR 1.1: Ответ на /start")
  void shouldReturnWelcomeMessageOnStartCommand() {
    long chatId = 12345L;
    botMessageProcessor.processUpdate(createUpdate("/start", chatId));

    verify(postRequestedFor(urlPathEqualTo("/tg-chat/" + chatId)));
    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=" + chatId)));
  }

  @Test
  @DisplayName("FR 1.1: Диалог /track -> ввод ссылки -> ввод тегов")
  void shouldFollowTrackDialogue() {
    long chatId = 777L;

    botMessageProcessor.processUpdate(createUpdate("/track", chatId));
    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=777"))
            .withRequestBody(containing("%D1%81%D1%81%D1%8B%D0%BB%D0%BA%D1%83")));

    botMessageProcessor.processUpdate(createUpdate("https://github.com/user/repo", chatId));
    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=777"))
            .withRequestBody(containing("%D1%82%D0%B5%D0%B3%D0%B8")));

    botMessageProcessor.processUpdate(createUpdate("java", chatId));
    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=777"))
            .withRequestBody(containing("%D1%83%D1%81%D0%BF%D0%B5%D1%88%D0%BD%D0%BE")));
  }

  @Test
  @DisplayName("FR 1.2: Диалог /untrack -> ввод ссылки")
  void shouldFollowUntrackDialogue() {
    long chatId = 444L;

    botMessageProcessor.processUpdate(createUpdate("/untrack", chatId));
    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=444"))
            .withRequestBody(containing("%D0%92%D0%B2%D0%B5%D0%B4%D0%B8%D1%82%D0%B5")));

    stubFor(
        delete(urlPathEqualTo("/links"))
            .willReturn(okJson("{\"url\":\"https://github.com/user/repo\"}")));

    botMessageProcessor.processUpdate(createUpdate("https://github.com/user/repo", chatId));

    verify(
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=444"))
            .withRequestBody(containing("%D1%83%D0%B4%D0%B0%D0%BB%D0%B5%D0%BD%D0%B0")));
  }

  @Test
  @DisplayName("FR 1.3: Фильтрация /list <tag>")
  void shouldFilterListByTag() {
    long chatId = 888L;

    stubFor(
        get(urlPathEqualTo("/links"))
            .willReturn(
                okJson(
                    """
            {
              "links": [
                {"url": "https://github.com/1", "tags": ["java"]},
                {"url": "https://github.com/2", "tags": ["python"]}
              ],
              "size": 2
            }
            """)));

    botMessageProcessor.processUpdate(createUpdate("/list java", chatId));

    verify(
        moreThanOrExactly(1),
        postRequestedFor(urlMatching("/.*/sendMessage"))
            .withRequestBody(containing("chat_id=888"))
            .withRequestBody(matching(".*https%3A%2F%2Fgithub.com%2F1.*")));
  }

  private Update createUpdate(String text, long chatId) {
    Chat mockChat = Instancio.of(Chat.class).set(field(Chat::id), chatId).create();
    Message mockMessage =
        Instancio.of(Message.class)
            .set(field(Message::text), text)
            .set(field(Message::chat), mockChat)
            .create();
    return Instancio.of(Update.class).set(field(Update::message), mockMessage).create();
  }
}
