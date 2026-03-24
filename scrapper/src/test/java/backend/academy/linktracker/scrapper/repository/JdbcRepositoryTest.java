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

    var links = linkRepository.getLinksEntities(chatId);
    assertThat(links).hasSize(1);
    assertThat(links.get(0).url()).isEqualTo(url);
    assertThat(links.get(0).tags()).containsAll(tags);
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

    var page1 = linkRepository.getAllLinksWithLastUpdate(2, 0);
    assertThat(page1).hasSize(2);

    var page2 = linkRepository.getAllLinksWithLastUpdate(2, 2);
    assertThat(page2).hasSize(1);
  }
}
