package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LinkService {
  private final LinkRepository repository;

  @Transactional
  public LinkResponse addLink(Long chatId, URI url, List<String> tags) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat with ID " + chatId + " is not registered");
    }

    repository.addLink(chatId, url, tags);

    return repository.getLinksEntities(chatId).stream()
        .filter(le -> le.url().equals(url))
        .findFirst()
        .map(le -> new LinkResponse().id(le.id()).url(le.url()).tags(le.tags()))
        .orElseThrow();
  }

  public List<LinkResponse> listAllExtended(Long chatId) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat not found");
    }
    return repository.getLinksEntities(chatId).stream()
        .map(le -> new LinkResponse().id(le.id()).url(le.url()).tags(le.tags()))
        .toList();
  }

  @Transactional
  public void removeLink(Long chatId, URI url) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat not found");
    }
    repository.removeLink(chatId, url);
  }
}
