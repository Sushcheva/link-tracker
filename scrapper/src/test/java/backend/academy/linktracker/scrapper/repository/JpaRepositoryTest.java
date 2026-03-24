package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.IntegrationTest;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.access-type=jpa")
@DisplayName("Интеграционные тесты JpaLinkServiceRepository")
class JpaRepositoryTest extends IntegrationTest {

  @Autowired private LinkRepository linkRepository;

  @Test
  @DisplayName("Должен корректно находить чаты по ссылке")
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
