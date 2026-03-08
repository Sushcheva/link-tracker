package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.exception.ResourceNotFoundException;
import backend.academy.linktracker.scrapper.repository.InMemoryLinkRepository;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkService {
  private final InMemoryLinkRepository repository;

  public LinkResponse addLink(Long chatId, URI url, List<String> tags) {
    if (!repository.isChatRegistered(chatId)) {
      throw new ResourceNotFoundException("Chat not found");
    }

    repository.addLink(chatId, url, tags);

    return repository.getLinksEntities(chatId).stream()
        .filter(le -> le.getUrl().equals(url))
        .findFirst()
        .map(le -> new LinkResponse().id(le.getId()).url(le.getUrl()).tags(le.getTags()))
        .orElseThrow();
  }

  public List<LinkResponse> listAllExtended(Long chatId) {
    if (!repository.isChatRegistered(chatId)) {
      throw new ResourceNotFoundException("Chat not found");
    }
    return repository.getLinksEntities(chatId).stream()
        .map(le -> new LinkResponse().id(le.getId()).url(le.getUrl()).tags(le.getTags()))
        .toList();
  }

  public void removeLink(Long chatId, URI url) {
    if (!repository.isChatRegistered(chatId)) {
      throw new ResourceNotFoundException("Chat not found");
    }
    repository.removeLink(chatId, url);
  }
}
