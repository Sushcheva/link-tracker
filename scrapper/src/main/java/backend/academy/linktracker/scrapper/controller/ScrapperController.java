package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.api.DefaultApi;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RateLimiter(name = "publicApiLimit")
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
    return ResponseEntity.ok(linkService.listLinks(tgChatId));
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
    linkService.unregisterChat(id);
    return ResponseEntity.ok().build();
  }
}
