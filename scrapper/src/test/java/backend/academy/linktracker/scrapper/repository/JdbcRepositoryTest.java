package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import backend.academy.linktracker.scrapper.IntegrationTest;
import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.access-type=jdbc")
@DisplayName("Интеграционные тесты JdbcLinkRepository")
class JdbcRepositoryTest extends IntegrationTest {

  @Autowired private LinkRepository linkRepository;

  @Test
  @DisplayName("Должен регистрировать чат и добавлять ссылку с тегами")
  void shouldRegisterChatAndAddLinkWithTags() {
    long chatId = 100L;
    URI url = URI.create("https://github.com/user/project");
    List<String> tags = List.of("java", "backend");

    linkRepository.registerChat(chatId);
    linkRepository.addLink(chatId, url, tags);

    var linksPage =
        linkRepository.getLinksEntities(
            chatId, org.springframework.data.domain.PageRequest.of(0, 10));

    var linksList = linksPage.getContent();

    assertThat(linksList).hasSize(1);
    assertThat(linksList.get(0).url()).isEqualTo(url);
    assertThat(linksList.get(0).tags()).containsAll(tags);
  }

  @Test
  @DisplayName("Должен выбрасывать исключение при повторном добавлении ссылки")
  void shouldThrowExceptionOnDuplicateLink() {
    long chatId = 101L;
    URI url = URI.create("https://github.com/user/unique");
    linkRepository.registerChat(chatId);
    linkRepository.addLink(chatId, url, null);

    assertThrows(AlreadyTrackingException.class, () -> linkRepository.addLink(chatId, url, null));
  }

  @Test
  @DisplayName("Проверка пагинации: получение ссылок порциями")
  void shouldReturnLinksWithPagination() {
    long chatId = 999L;
    linkRepository.registerChat(chatId);

    linkRepository.addLink(chatId, URI.create("https://link1.com"), null);
    linkRepository.addLink(chatId, URI.create("https://link2.com"), null);
    linkRepository.addLink(chatId, URI.create("https://link3.com"), null);

    // Вместо (2, 0) передаем PageRequest.of(номер_страницы, размер)
    var page1 =
        linkRepository.getAllLinksWithLastUpdate(
            org.springframework.data.domain.PageRequest.of(0, 2));
    assertThat(page1.getContent()).hasSize(2);
    assertThat(page1.getTotalElements()).isEqualTo(3); // Проверяем, что Page знает об общем кол-ве

    var page2 =
        linkRepository.getAllLinksWithLastUpdate(
            org.springframework.data.domain.PageRequest.of(1, 2));
    assertThat(page2.getContent()).hasSize(1);
  }
}
