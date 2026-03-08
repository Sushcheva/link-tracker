package backend.academy.linktracker.scrapper;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import backend.academy.linktracker.scrapper.controller.ScrapperController;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.exception.ResourceNotFoundException;
import backend.academy.linktracker.scrapper.repository.InMemoryLinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ScrapperController.class)
class ScrapperControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private LinkService linkService;

  @MockitoBean private InMemoryLinkRepository chatRepository;

  @Test
  @DisplayName("3.1: Регистрация чата и добавление ссылки")
  void shouldRegisterChatAndAddLink() throws Exception {
    long chatId = 1L;
    String urlString = "https://github.com/user/repo";
    URI url = URI.create(urlString);
    LinkResponse mockResponse = new LinkResponse().id(123L).url(url).tags(List.of());

    when(linkService.addLink(eq(chatId), any(URI.class), any())).thenReturn(mockResponse);
    when(linkService.listAllExtended(chatId)).thenReturn(List.of(mockResponse));

    mockMvc.perform(post("/tg-chat/" + chatId)).andExpect(status().isOk());
    mockMvc
        .perform(
            post("/links")
                .header("Tg-Chat-Id", chatId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"link\": \"" + urlString + "\", \"tags\": []}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.url").value(urlString))
        .andExpect(jsonPath("$.id").value(123));

    mockMvc
        .perform(get("/links").header("Tg-Chat-Id", chatId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.links[0].url").value(urlString))
        .andExpect(jsonPath("$.links[0].id").value(123));
  }

  @Test
  @DisplayName("3.3: Удаление из несуществующего чата (404)")
  void shouldReturn404OnUntrackingFromNonExistentChat() throws Exception {

    doThrow(new ResourceNotFoundException("Chat not found"))
        .when(linkService)
        .removeLink(eq(999L), any());

    mockMvc
        .perform(
            delete("/links")
                .header("Tg-Chat-Id", 999)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"link\": \"https://github.com/user/repo\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("3.4: Добавление ссылки в несуществующий чат (400-404)")
  void shouldReturnErrorWhenAddingLinkToUnknownChat() throws Exception {
    doThrow(new ResourceNotFoundException("Chat not found"))
        .when(linkService)
        .addLink(eq(2L), any(), any());

    mockMvc
        .perform(
            post("/links")
                .header("Tg-Chat-Id", 2)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"link\": \"https://github.com/user/repo\", \"tags\": []}"))
        .andExpect(status().is4xxClientError());
  }

  @Test
  @DisplayName("3.5: Работа с удаленным чатом")
  void shouldFailAfterChatDeletion() throws Exception {
    long chatId = 10L;

    doThrow(new ResourceNotFoundException("Chat was deleted"))
        .when(linkService)
        .addLink(eq(10L), any(), any());

    mockMvc.perform(post("/tg-chat/" + chatId)).andExpect(status().isOk());

    mockMvc.perform(delete("/tg-chat/" + chatId)).andExpect(status().isOk());

    mockMvc
        .perform(
            post("/links")
                .header("Tg-Chat-Id", chatId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"link\": \"https://github.com/user/repo\", \"tags\": []}"))
        .andExpect(status().is4xxClientError());
  }
}
