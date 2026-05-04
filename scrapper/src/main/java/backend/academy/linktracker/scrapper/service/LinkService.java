package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LinkService {
  private final LinkRepository repository;

  @Transactional
  @CacheEvict(value = "links", key = "#chatId")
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
  @CacheEvict(value = "links", key = "#chatId")
  public void removeLink(Long chatId, URI url) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat not found");
    }
    repository.removeLink(chatId, url);
  }

  @Cacheable(value = "links", key = "#chatId")
  public ListLinksResponse listLinks(Long chatId) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat not found");
    }

    List<LinkResponse> allLinks = new ArrayList<>();
    int pageNum = 0;
    int pageSize = 100;
    boolean hasMore = true;

    while (hasMore) {
      Page<LinkEntity> page =
          repository.getLinksEntities(chatId, PageRequest.of(pageNum, pageSize));

      allLinks.addAll(
          page.getContent().stream()
              .map(l -> new LinkResponse().id(l.id()).url(l.url()).tags(l.tags()))
              .toList());

      hasMore = page.hasNext();
      pageNum++;
    }

    return new ListLinksResponse().links(allLinks).size(allLinks.size());
  }

  @Transactional
  @CacheEvict(value = "links", key = "#chatId")
  public void unregisterChat(Long chatId) {
    repository.removeChat(chatId);
  }
}
