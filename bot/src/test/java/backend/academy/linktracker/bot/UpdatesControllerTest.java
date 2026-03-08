package backend.academy.linktracker.bot;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.controller.UpdatesController;
import backend.academy.linktracker.bot.service.BotMessageProcessor; // ПРОВЕРЬ ИМЯ СВОЕГО СЕРВИСА
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UpdatesController.class) // Тестируем только этот контроллер
class UpdatesControllerTest {

  @Autowired private MockMvc mockMvc;

  private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

  @MockitoBean private BotMessageProcessor botMessageProcessor;

  @MockitoBean private com.pengrad.telegrambot.TelegramBot telegramBot;

  @Test
  @DisplayName("Контракт: POST /updates возвращает 200 при валидных данных")
  void shouldReturn200OnValidUpdate() throws Exception {
    LinkUpdate update =
        new LinkUpdate()
            .id(1L)
            .url(URI.create("https://github.com/user/repo"))
            .description("New commit found")
            .tgChatIds(List.of(12345L));

    mockMvc
        .perform(
            post("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("Контракт: POST /updates возвращает 400 при некорректных данных")
  void shouldReturn400OnInvalidData() throws Exception {
    mockMvc
        .perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().is4xxClientError());
  }
}
