package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class JdbcLinkRepository implements LinkRepository {
  private final JdbcTemplate jdbcTemplate;

  @Override
  @Transactional
  public void addLink(long chatId, URI link, List<String> tags) {
    Long linkId =
        jdbcTemplate.queryForObject(
            "INSERT INTO links (url) VALUES (?) ON CONFLICT (url) "
                + "DO UPDATE SET url = EXCLUDED.url RETURNING id",
            Long.class,
            link.toString());

    Integer exists =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM subscriptions WHERE chat_id = ? AND link_id = ?",
            Integer.class,
            chatId,
            linkId);

    if (exists != null && exists > 0) {
      throw new AlreadyTrackingException("Вы уже подписаны на эту ссылку");
    }

    jdbcTemplate.update(
        "INSERT INTO subscriptions (chat_id, link_id) VALUES (?, ?)", chatId, linkId);

    if (tags != null) {
      for (String tag : tags) {
        addTag(chatId, link, tag);
      }
    }
  }

  @Override
  public List<LinkEntity> getLinksEntities(long chatId) {
    return getLinksEntities(chatId, 100, 0);
  }

  @Override
  public List<LinkEntity> getLinksEntities(long chatId, int limit, int offset) {
    String sql =
        """
            SELECT l.id, l.url FROM links l
            JOIN subscriptions s ON l.id = s.link_id
            WHERE s.chat_id = ?
            ORDER BY l.id
            LIMIT ? OFFSET ?
            """;
    return jdbcTemplate.query(
        sql,
        (rs, rowNum) -> {
          URI uri = URI.create(rs.getString("url"));
          return new LinkEntity(rs.getLong("id"), uri, getTags(chatId, uri));
        },
        chatId,
        limit,
        offset);
  }

  @Override
  public void addTag(long chatId, URI link, String tag) {
    String sql =
        """
            INSERT INTO link_tags (subscription_chat_id, subscription_link_id, tag_name)
            VALUES (?, (SELECT id FROM links WHERE url = ?), ?)
            ON CONFLICT DO NOTHING
            """;
    jdbcTemplate.update(sql, chatId, link.toString(), tag);
  }

  @Override
  public void removeTag(long chatId, URI link, String tag) {
    String sql =
        """
            DELETE FROM link_tags
            WHERE subscription_chat_id = ?
            AND subscription_link_id = (SELECT id FROM links WHERE url = ?)
            AND tag_name = ?
            """;
    jdbcTemplate.update(sql, chatId, link.toString(), tag);
  }

  @Override
  public List<String> getTags(long chatId, URI link) {
    List<Long> ids =
        jdbcTemplate.queryForList(
            "SELECT id FROM links WHERE url = ?", Long.class, link.toString());

    if (ids.isEmpty()) {
      return List.of();
    }

    long linkId = ids.get(0);

    String sql =
        """
        SELECT tag_name FROM link_tags
        WHERE subscription_chat_id = ? AND subscription_link_id = ?
        """;
    return jdbcTemplate.queryForList(sql, String.class, chatId, linkId);
  }

  @Override
  public void registerChat(long chatId) {
    jdbcTemplate.update(
        "INSERT INTO chats (chat_id, registered_at) VALUES (?, NOW()) ON CONFLICT (chat_id) DO NOTHING",
        chatId);
  }

  @Override
  public void removeChat(long chatId) {
    jdbcTemplate.update("DELETE FROM chats WHERE chat_id = ?", chatId);
  }

  @Override
  public boolean isChatRegistered(long chatId) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM chats WHERE chat_id = ?", Integer.class, chatId);
    return count != null && count > 0;
  }

  @Override
  public void removeLink(long chatId, URI link) {
    jdbcTemplate.update(
        "DELETE FROM subscriptions WHERE chat_id = ? AND link_id = (SELECT id FROM links WHERE url = ?)",
        chatId,
        link.toString());
  }

  @Override
  public List<URI> getLinks(long chatId) {
    return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
  }

  @Override
  public List<Long> getChatsByLink(URI uri) {
    return jdbcTemplate.queryForList(
        "SELECT chat_id FROM subscriptions s JOIN links l ON s.link_id = l.id WHERE l.url = ?",
        Long.class,
        uri.toString());
  }

  @Override
  public Map<URI, OffsetDateTime> getAllLinksWithLastUpdate(int limit, int offset) {
    String sql = "SELECT url, last_check_time FROM links ORDER BY id LIMIT ? OFFSET ?";

    return jdbcTemplate.query(
        sql,
        rs -> {
          Map<URI, OffsetDateTime> result = new HashMap<>();
          while (rs.next()) {
            String url = rs.getString("url");
            java.sql.Timestamp ts = rs.getTimestamp("last_check_time");

            result.put(
                URI.create(url),
                ts != null
                    ? ts.toInstant().atOffset(java.time.ZoneOffset.UTC)
                    : OffsetDateTime.now());
          }
          return result;
        },
        limit,
        offset);
  }

  @Override
  public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
    jdbcTemplate.update(
        "UPDATE links SET last_check_time = ? WHERE url = ?", newTime, uri.toString());
  }
}
