package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class JdbcLinkRepository implements LinkRepository {
  private final JdbcClient jdbcClient;

  @Override
  public Page<LinkEntity> getLinksEntities(long chatId) {
    return getLinksEntities(chatId, PageRequest.of(0, 100));
  }

  @Override
  public List<URI> getLinks(long chatId) {
    return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
  }

  @Override
  @Transactional
  public void registerChat(long chatId) {
    jdbcClient
        .sql(
            "INSERT INTO chats (chat_id, registered_at) VALUES (:id, NOW()) ON CONFLICT (chat_id) DO NOTHING")
        .param("id", chatId)
        .update();
  }

  @Override
  public void removeChat(long chatId) {
    jdbcClient.sql("DELETE FROM chats WHERE chat_id = :id").param("id", chatId).update();
  }

  @Override
  public boolean isChatRegistered(long chatId) {
    return jdbcClient
            .sql("SELECT count(*) FROM chats WHERE chat_id = :id")
            .param("id", chatId)
            .query(Integer.class)
            .single()
        > 0;
  }

  @Override
  @Transactional
  public void addLink(long chatId, URI link, List<String> tags) {
    Long linkId =
        jdbcClient
            .sql(
                """
                INSERT INTO links (url) VALUES (:url)
                ON CONFLICT (url) DO UPDATE SET url = EXCLUDED.url
                RETURNING id
                """)
            .param("url", link.toString())
            .query(Long.class)
            .single();

    boolean exists =
        jdbcClient
                .sql(
                    "SELECT count(*) FROM subscriptions WHERE chat_id = :chatId AND link_id = :linkId")
                .param("chatId", chatId)
                .param("linkId", linkId)
                .query(Integer.class)
                .single()
            > 0;

    if (exists) {
      throw new AlreadyTrackingException("Вы уже подписаны на эту ссылку");
    }

    jdbcClient
        .sql("INSERT INTO subscriptions (chat_id, link_id) VALUES (:chatId, :linkId)")
        .param("chatId", chatId)
        .param("linkId", linkId)
        .update();

    if (tags != null) {
      tags.forEach(tag -> addTag(chatId, link, tag));
    }
  }

  @Override
  @Transactional
  public void removeLink(long chatId, URI link) {
    jdbcClient
        .sql(
            "DELETE FROM subscriptions WHERE chat_id = :chatId AND link_id = (SELECT id FROM links WHERE url = :url)")
        .param("chatId", chatId)
        .param("url", link.toString())
        .update();
  }

  @Override
  public Page<LinkEntity> getLinksEntities(long chatId, Pageable pageable) {

    Long total =
        jdbcClient
            .sql("SELECT count(*) FROM subscriptions WHERE chat_id = :id")
            .param("id", chatId)
            .query(Long.class)
            .single();

    List<LinkEntity> content =
        jdbcClient
            .sql(
                """
                SELECT l.id, l.url FROM links l
                JOIN subscriptions s ON l.id = s.link_id
                WHERE s.chat_id = :id
                ORDER BY l.id
                LIMIT :limit OFFSET :offset
                """)
            .param("id", chatId)
            .param("limit", pageable.getPageSize())
            .param("offset", pageable.getOffset())
            .query(
                (rs, rowNum) -> {
                  URI uri = URI.create(rs.getString("url"));
                  return new LinkEntity(rs.getLong("id"), uri, getTags(chatId, uri));
                })
            .list();

    return new PageImpl<>(content, pageable, total);
  }

  @Override
  public Page<Map.Entry<URI, OffsetDateTime>> getAllLinksWithLastUpdate(Pageable pageable) {
    Long total = jdbcClient.sql("SELECT count(*) FROM links").query(Long.class).single();

    List<Map.Entry<URI, OffsetDateTime>> content =
        jdbcClient
            .sql(
                """
                SELECT url, last_check_time FROM links
                ORDER BY id
                LIMIT :limit OFFSET :offset
                """)
            .param("limit", pageable.getPageSize())
            .param("offset", pageable.getOffset())
            .query(
                (rs, rowNum) -> {
                  URI url = URI.create(rs.getString("url"));
                  java.sql.Timestamp ts = rs.getTimestamp("last_check_time");
                  OffsetDateTime time =
                      (ts != null) ? ts.toInstant().atOffset(ZoneOffset.UTC) : OffsetDateTime.now();
                  return Map.entry(url, time);
                })
            .list();

    return new PageImpl<>(content, pageable, total);
  }

  @Override
  public void addTag(long chatId, URI link, String tag) {
    jdbcClient
        .sql(
            """
                INSERT INTO link_tags (subscription_chat_id, subscription_link_id, tag_name)
                VALUES (:chatId, (SELECT id FROM links WHERE url = :url), :tag)
                ON CONFLICT DO NOTHING
                """)
        .param("chatId", chatId)
        .param("url", link.toString())
        .param("tag", tag)
        .update();
  }

  @Override
  public void removeTag(long chatId, URI link, String tag) {
    jdbcClient
        .sql(
            """
                DELETE FROM link_tags
                WHERE subscription_chat_id = :chatId
                AND subscription_link_id = (SELECT id FROM links WHERE url = :url)
                AND tag_name = :tag
                """)
        .param("chatId", chatId)
        .param("url", link.toString())
        .param("tag", tag)
        .update();
  }

  @Override
  public List<String> getTags(long chatId, URI link) {
    return jdbcClient
        .sql(
            """
                SELECT tag_name FROM link_tags
                WHERE subscription_chat_id = :chatId
                AND subscription_link_id = (SELECT id FROM links WHERE url = :url)
                """)
        .param("chatId", chatId)
        .param("url", link.toString())
        .query(String.class)
        .list();
  }

  @Override
  public List<Long> getChatsByLink(URI uri) {
    return jdbcClient
        .sql(
            """
                SELECT chat_id FROM subscriptions s
                JOIN links l ON s.link_id = l.id
                WHERE l.url = :url
                """)
        .param("url", uri.toString())
        .query(Long.class)
        .list();
  }

  @Override
  public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
    jdbcClient
        .sql("UPDATE links SET last_check_time = :time WHERE url = :url")
        .param("time", newTime)
        .param("url", uri.toString())
        .update();
  }
}
