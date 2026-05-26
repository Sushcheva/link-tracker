package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import com.github.benmanes.caffeine.cache.Cache;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LinkService {
  private final LinkRepository repository;
  private final Cache<String, ListLinksResponse> localCache;
  private final RedisTemplate<String, ListLinksResponse> redisTemplate;

  private static final String CACHE_KEY_PREFIX = "links::";

  @Value("${app.redis.ttl:PT10M}")
  private Duration ttl;

  @Transactional
  public LinkResponse addLink(Long chatId, URI url, List<String> tags) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat with ID " + chatId + " is not registered");
    }
    repository.addLink(chatId, url, tags);
    invalidateCache(chatId);

    return repository.getLinksEntities(chatId).stream()
        .filter(le -> le.url().equals(url))
        .findFirst()
        .map(le -> new LinkResponse().id(le.id()).url(le.url()).tags(le.tags()))
        .orElseThrow();
  }

  @Transactional
  public void removeLink(Long chatId, URI url) {
    if (!repository.isChatRegistered(chatId)) {
      throw new BadRequestException("Chat not found");
    }
    repository.removeLink(chatId, url);
    invalidateCache(chatId);
  }

  public ListLinksResponse listLinks(Long chatId) {
    String cacheKey = CACHE_KEY_PREFIX + chatId;
    ListLinksResponse localCached = localCache.getIfPresent(cacheKey);
    if (localCached != null) return localCached;
    ListLinksResponse cached = redisTemplate.opsForValue().get(cacheKey);
    if (cached != null) {
      localCache.put(cacheKey, cached);
      return cached;
    }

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

    ListLinksResponse response = new ListLinksResponse().links(allLinks).size(allLinks.size());

    redisTemplate.opsForValue().set(cacheKey, response, ttl);
    localCache.put(cacheKey, response);

    return response;
  }

  @Transactional
  public void unregisterChat(Long chatId) {
    repository.removeChat(chatId);
    invalidateCache(chatId);
  }

  private void invalidateCache(Long chatId) {
    String key = CACHE_KEY_PREFIX + chatId;
    localCache.invalidate(key);
    redisTemplate.delete(key);
  }
}
