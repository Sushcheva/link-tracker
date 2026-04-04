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
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
public class JdbcLinkRepository implements LinkRepository {
  private final JdbcClient jdbcClient;
  private final ObjectMapper objectMapper;

  @Override
  public Page<LinkEntity> getLinksEntities(long chatId) {
    return getLinksEntities(chatId, PageRequest.of(0, 100));
  }

  @Override
  public List<URI> getLinks(long chatId) {
    return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
  }

  @Override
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
                SELECT l.id, l.url, s.tags
                FROM links l
                JOIN subscriptions s ON l.id = s.link_id
                WHERE s.chat_id = :id
                ORDER BY l.id
                LIMIT :limit OFFSET :offset
                """)
            .param("id", chatId)
            .param("limit", pageable.getPageSize())
            .param("offset", pageable.getOffset())
            .query(
                (rs, _) -> {
                  URI uri = URI.create(rs.getString("url"));
                  String tagsJson = rs.getString("tags");
                  List<String> tags = deserializeTags(tagsJson);

                  return new LinkEntity(rs.getLong("id"), uri, tags);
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
                (rs, _) -> {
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
                UPDATE subscriptions s
                SET tags = CASE
                    WHEN tags IS NULL THEN jsonb_build_array(:tag)
                    WHEN NOT (tags @> jsonb_build_array(:tag)) THEN tags || jsonb_build_array(:tag)
                    ELSE tags
                END
                FROM links l
                WHERE s.link_id = l.id AND s.chat_id = :chatId AND l.url = :url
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
                UPDATE subscriptions s
                SET tags = tags - :tag
                FROM links l
                WHERE s.link_id = l.id AND s.chat_id = :chatId AND l.url = :url
                """)
        .param("chatId", chatId)
        .param("url", link.toString())
        .param("tag", tag)
        .update();
  }

  @Override
  public boolean isChatRegistered(long chatId) {
    return jdbcClient
        .sql("SELECT EXISTS(SELECT 1 FROM chats WHERE chat_id = :id)")
        .param("id", chatId)
        .query(Boolean.class)
        .single();
  }

  @Override
  public void removeLink(long chatId, URI link) {
    jdbcClient
        .sql(
            """
                DELETE FROM subscriptions s
                USING links l
                WHERE s.link_id = l.id
                AND s.chat_id = :chatId
                AND l.url = :url
                """)
        .param("chatId", chatId)
        .param("url", link.toString())
        .update();
  }

  @Override
  public List<String> getTags(long chatId, URI link) {
    String tagsJson =
        jdbcClient
            .sql(
                """
                SELECT s.tags FROM subscriptions s
                JOIN links l ON s.link_id = l.id
                WHERE s.chat_id = :chatId AND l.url = :url
                """)
            .param("chatId", chatId)
            .param("url", link.toString())
            .query(String.class)
            .optional()
            .orElse("[]");

    return deserializeTags(tagsJson);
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

    boolean alreadySubscribed =
        jdbcClient
            .sql(
                """
                SELECT EXISTS(SELECT 1 FROM subscriptions WHERE chat_id = :chatId AND link_id = :linkId)
                """)
            .param("chatId", chatId)
            .param("linkId", linkId)
            .query(Boolean.class)
            .single();

    if (alreadySubscribed) {
      throw new AlreadyTrackingException("Вы уже подписаны");
    }

    jdbcClient
        .sql(
            "INSERT INTO subscriptions (chat_id, link_id, tags) VALUES (:chatId, :linkId, :tags::jsonb)")
        .param("chatId", chatId)
        .param("linkId", linkId)
        .param("tags", serializeTags(tags))
        .update();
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

  private String serializeTags(List<String> tags) {
    try {
      return objectMapper.writeValueAsString(tags != null ? tags : List.of());
    } catch (Exception e) {
      return "[]";
    }
  }

  private List<String> deserializeTags(String json) {
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (Exception e) {
      return List.of();
    }
  }
}
