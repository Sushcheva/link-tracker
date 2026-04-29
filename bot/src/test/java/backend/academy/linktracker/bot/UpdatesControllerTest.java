package backend.academy.linktracker.bot;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.controller.UpdatesController;
import backend.academy.linktracker.bot.service.BotMessageProcessor;
import backend.academy.linktracker.bot.service.NotificationService;
import backend.academy.linktracker.bot.service.ScrapperQueueConsumer;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengrad.telegrambot.TelegramBot;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    value = UpdatesController.class,
    properties = {
      "spring.kafka.listener.auto-startup=false",
      "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration"
    })
class UpdatesControllerTest {
  @MockitoBean private ScrapperQueueConsumer myKafkaListenerService;

  @Autowired private MockMvc mockMvc;

  @MockitoBean private NotificationService notificationService;

  private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

  @MockitoBean private BotMessageProcessor botMessageProcessor;

  @MockitoBean private TelegramBot telegramBot;

  @Test
  @DisplayName("Контракт: POST /updates возвращает 200 при валидных данных")
  void shouldReturn200OnValidUpdate() throws Exception {
    LinkUpdate update =
        new LinkUpdate()
            .id(1L)
            .url(URI.create("https://github.com/user/repo"))
            .description("New update")
            .tgChatIds(List.of(12345L));

    mockMvc
        .perform(
            post("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("Контракт: POST /updates возвращает 400 при пустом теле")
  void shouldReturn400OnEmptyBody() throws Exception {
    mockMvc
        .perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("Контракт: POST /updates возвращает 400 при отсутствии обязательных полей")
  void shouldReturn400OnMissingFields() throws Exception {
    String invalidJson = "{\"id\": 1, \"description\": \"test\", \"tgChatIds\": [1]}";

    mockMvc
        .perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
        .andExpect(status().isBadRequest());
  }
}
