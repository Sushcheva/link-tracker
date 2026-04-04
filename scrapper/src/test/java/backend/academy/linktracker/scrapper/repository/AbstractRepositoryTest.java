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
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

public abstract class AbstractRepositoryTest extends IntegrationTest {

  @Autowired protected LinkRepository linkRepository;

  @Test
  @DisplayName("Должен регистрировать чат и добавлять ссылку с тегами (JSONB)")
  @Transactional
  void shouldRegisterChatAndAddLinkWithTags() {
    long chatId = 100L;
    URI url = URI.create("https://github.com/user/project");
    List<String> tags = List.of("java", "backend");

    linkRepository.registerChat(chatId);
    linkRepository.addLink(chatId, url, tags);

    var linksPage = linkRepository.getLinksEntities(chatId, PageRequest.of(0, 10));
    var linksList = linksPage.getContent();

    assertThat(linksList).hasSize(1);
    assertThat(linksList.getFirst().url()).isEqualTo(url);
    assertThat(linksList.getFirst().tags()).containsExactlyInAnyOrderElementsOf(tags);
  }

  @Test
  @Transactional
  @DisplayName("Должен выбрасывать исключение при повторном добавлении ссылки")
  void shouldThrowExceptionOnDuplicateLink() {
    long chatId = 101L;
    URI url = URI.create("https://github.com/user/unique");
    linkRepository.registerChat(chatId);
    linkRepository.addLink(chatId, url, null);

    assertThrows(AlreadyTrackingException.class, () -> linkRepository.addLink(chatId, url, null));
  }

  @Test
  @Transactional
  @DisplayName("Проверка пагинации: получение ссылок порциями")
  void shouldReturnLinksWithPagination() {
    long chatId = 999L;
    linkRepository.registerChat(chatId);

    linkRepository.addLink(chatId, URI.create("https://link1.com"), null);
    linkRepository.addLink(chatId, URI.create("https://link2.com"), null);
    linkRepository.addLink(chatId, URI.create("https://link3.com"), null);

    var page1 = linkRepository.getAllLinksWithLastUpdate(PageRequest.of(0, 2));
    assertThat(page1.getContent()).hasSize(2);
    assertThat(page1.getTotalElements()).isEqualTo(3);

    var page2 = linkRepository.getAllLinksWithLastUpdate(PageRequest.of(1, 2));
    assertThat(page2.getContent()).hasSize(1);
  }

  @Test
  @Transactional
  @DisplayName("Должен корректно находить чаты по ссылке (N+1 check)")
  void shouldFindChatsByLink() {
    long chat1 = 1L;
    long chat2 = 2L;
    URI url = URI.create("https://stackoverflow.com/questions/1");

    linkRepository.registerChat(chat1);
    linkRepository.registerChat(chat2);
    linkRepository.addLink(chat1, url, null);
    linkRepository.addLink(chat2, url, null);

    List<Long> chatIds = linkRepository.getChatsByLink(url);
    assertThat(chatIds).containsExactlyInAnyOrder(chat1, chat2);
  }

  @Test
  @Transactional
  @DisplayName("Должен удалять ссылку для конкретного чата")
  void shouldRemoveLinkForSpecificChat() {
    long chatId = 3L;
    URI url = URI.create("https://github.com/test/repo");
    linkRepository.registerChat(chatId);
    linkRepository.addLink(chatId, url, null);

    linkRepository.removeLink(chatId, url);

    assertThat(linkRepository.getLinks(chatId)).isEmpty();
  }
}
