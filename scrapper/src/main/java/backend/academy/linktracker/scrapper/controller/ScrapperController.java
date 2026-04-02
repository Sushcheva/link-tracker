package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.api.DefaultApi;
import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.repository.LinkRepository; // Интерфейс!
import backend.academy.linktracker.scrapper.service.LinkService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ScrapperController implements DefaultApi {

  private final LinkService linkService;
  private final LinkRepository chatRepository;

  @Override
  public ResponseEntity<LinkResponse> linksPost(Long tgChatId, AddLinkRequest addLinkRequest) {
    LinkResponse response =
        linkService.addLink(tgChatId, addLinkRequest.getLink(), addLinkRequest.getTags());
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<ListLinksResponse> linksGet(Long tgChatId) {
    List<LinkResponse> allLinks = new ArrayList<>();
    int pageNum = 0;
    int pageSize = 100;
    boolean hasMore = true;

    while (hasMore) {
      Page<LinkEntity> page =
          chatRepository.getLinksEntities(tgChatId, PageRequest.of(pageNum, pageSize));

      allLinks.addAll(
          page.getContent().stream().map(l -> new LinkResponse().id(l.id()).url(l.url())).toList());

      hasMore = page.hasNext();
      pageNum++;
    }

    return ResponseEntity.ok(new ListLinksResponse().links(allLinks).size(allLinks.size()));
  }

  @Override
  public ResponseEntity<LinkResponse> linksDelete(
      Long tgChatId, RemoveLinkRequest removeLinkRequest) {
    linkService.removeLink(tgChatId, removeLinkRequest.getLink());
    return ResponseEntity.ok(new LinkResponse().url(removeLinkRequest.getLink()));
  }

  @Override
  public ResponseEntity<Void> tgChatIdPost(Long id) {
    chatRepository.registerChat(id);
    return ResponseEntity.ok().build();
  }

  @Override
  public ResponseEntity<Void> tgChatIdDelete(Long id) {
    chatRepository.removeChat(id);
    return ResponseEntity.ok().build();
  }
}
