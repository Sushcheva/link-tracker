//package backend.academy.linktracker.scrapper.repository;
//
//import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
//import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
//import java.net.URI;
//import java.time.OffsetDateTime;
//import java.util.*;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.atomic.AtomicLong;
//import lombok.AllArgsConstructor;
//import lombok.Getter;
//import lombok.Setter;
//import org.springframework.stereotype.Repository;
//
//@Repository
//public class InMemoryLinkRepository implements LinkRepository {
//
//
//  private final AtomicLong idGenerator = new AtomicLong(1);
//  private final Map<URI, OffsetDateTime> lastUpdates = new ConcurrentHashMap<>();
//  private final Map<Long, Set<LinkEntity>> chatLinks = new ConcurrentHashMap<>();
//
//  public void registerChat(long chatId) {
//
//    chatLinks.computeIfAbsent(chatId, k -> ConcurrentHashMap.newKeySet());
//  }
//
//  public void removeChat(long chatId) {
//    chatLinks.remove(chatId);
//  }
//
//  public boolean isChatRegistered(long chatId) {
//    return chatLinks.containsKey(chatId);
//  }
//
//  public void addLink(long chatId, URI link, List<String> tags) {
//    Set<LinkEntity> links = chatLinks.get(chatId);
//    if (links == null) {
//      return;
//    }
//
//    boolean alreadyExists = links.stream().anyMatch(le -> le.getUrl().equals(link));
//    if (alreadyExists) {
//      throw new AlreadyTrackingException("Ссылка уже отслеживается");
//    }
//
//    LinkEntity newEntry =
//        new LinkEntity(
//            idGenerator.getAndIncrement(),
//            link,
//            tags != null ? new ArrayList<>(tags) : new ArrayList<>());
//
//    links.add(newEntry);
//    lastUpdates.putIfAbsent(link, OffsetDateTime.now());
//  }
//
//  public void removeLink(long chatId, URI link) {
//    Set<LinkEntity> links = chatLinks.get(chatId);
//    if (links != null) {
//      links.removeIf(le -> le.getUrl().equals(link));
//    }
//  }
//
//  public List<LinkEntity> getLinksEntities(long chatId) {
//    Set<LinkEntity> links = chatLinks.get(chatId);
//    return links == null ? List.of() : new ArrayList<>(links);
//  }
//
//  public List<URI> getLinks(long chatId) {
//    Set<LinkEntity> links = chatLinks.getOrDefault(chatId, Set.of());
//    return links.stream().map(LinkEntity::getUrl).toList();
//  }
//
//  public List<Long> getChatsByLink(URI uri) {
//    return chatLinks.entrySet().stream()
//        .filter(entry -> entry.getValue().stream().anyMatch(le -> le.getUrl().equals(uri)))
//        .map(Map.Entry::getKey)
//        .toList();
//  }
//
//  public Map<URI, OffsetDateTime> getAllLinksWithLastUpdate() {
//    return Collections.unmodifiableMap(lastUpdates);
//  }
//
//  public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
//    lastUpdates.put(uri, newTime);
//  }
//}
