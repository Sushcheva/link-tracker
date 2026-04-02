package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LinkRepository {
  void registerChat(long chatId);

  void addTag(long chatId, URI link, String tag);

  void removeTag(long chatId, URI link, String tag);

  List<String> getTags(long chatId, URI link);

  void removeChat(long chatId);

  boolean isChatRegistered(long chatId);

  void addLink(long chatId, URI link, List<String> tags);

  void removeLink(long chatId, URI link);

  Page<LinkEntity> getLinksEntities(long chatId);

  List<URI> getLinks(long chatId);

  List<Long> getChatsByLink(URI uri);

  Page<LinkEntity> getLinksEntities(long chatId, Pageable pageable);

  Page<Map.Entry<URI, OffsetDateTime>> getAllLinksWithLastUpdate(Pageable pageable);

  void updateLastCheckTime(URI uri, OffsetDateTime newTime);
}
