package backend.academy.linktracker.scrapper.repository.jdbc;


import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.time.OffsetDateTime;
import org.springframework.transaction.annotation.Transactional;

import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import java.util.HashMap;

@Repository
@RequiredArgsConstructor
public class JdbcLinkRepository implements LinkRepository {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void registerChat(long chatId) {
        jdbcTemplate.update(
            "INSERT INTO chats (chat_id, registered_at) VALUES (?, NOW()) ON CONFLICT (chat_id) DO NOTHING",
            chatId
        );
    }

    @Override
    public void removeChat(long chatId) {
        jdbcTemplate.update("DELETE FROM chats WHERE chat_id = ?", chatId);
    }

    @Override
    public boolean isChatRegistered(long chatId) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM chats WHERE chat_id = ?", Integer.class, chatId);
        return count != null && count > 0;
    }

    @Override
    @Transactional
    public void addLink(long chatId, URI link, List<String> tags) {
        Long linkId = jdbcTemplate.queryForObject(
            "INSERT INTO links (url) VALUES (?) ON CONFLICT (url) " +
                "DO UPDATE SET url = EXCLUDED.url RETURNING id",
            Long.class, link.toString());
        Integer exists = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM subscriptions WHERE chat_id = ? AND link_id = ?",
            Integer.class, chatId, linkId);

        if (exists != null && exists > 0) {
            throw new AlreadyTrackingException("Вы уже подписаны на эту ссылку");
        }

        jdbcTemplate.update("INSERT INTO subscriptions (chat_id, link_id) VALUES (?, ?)", chatId, linkId);

        if (tags != null) {
            for (String tag : tags) {
                jdbcTemplate.update(
                    "INSERT INTO link_tags (subscription_chat_id, subscription_link_id, tag_name) VALUES (?, ?, ?)",
                    chatId, linkId, tag);
            }
        }
    }

    @Override
    public void removeLink(long chatId, URI link) {
        jdbcTemplate.update(
            "DELETE FROM subscriptions WHERE chat_id = ? AND link_id = (SELECT id FROM links WHERE url = ?)",
            chatId, link.toString());
    }

    @Override
    public List<LinkEntity> getLinksEntities(long chatId) {
        String sql = """
            SELECT l.id, l.url FROM links l
            JOIN subscriptions s ON l.id = s.link_id
            WHERE s.chat_id = ?
            """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            long linkId = rs.getLong("id");
            List<String> tags = jdbcTemplate.queryForList(
                "SELECT tag_name FROM link_tags WHERE subscription_chat_id = ? AND subscription_link_id = ?",
                String.class, chatId, linkId);
            return new LinkEntity(linkId, URI.create(rs.getString("url")), tags);
        }, chatId);
    }

    @Override
    public List<URI> getLinks(long chatId) {
        return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
    }

    @Override
    public List<Long> getChatsByLink(URI uri) {
        return jdbcTemplate.queryForList(
            "SELECT chat_id FROM subscriptions s JOIN links l ON s.link_id = l.id WHERE l.url = ?",
            Long.class, uri.toString());
    }

    @Override
    public Map<URI, OffsetDateTime> getAllLinksWithLastUpdate() {
        String sql = "SELECT url, last_check_time FROM links";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        Map<URI, OffsetDateTime> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            result.put(
                URI.create((String) row.get("url")),
                ((java.sql.Timestamp) row.get("last_check_time")).toInstant().atOffset(java.time.ZoneOffset.UTC)
            );
        }
        return result;
    }

    @Override
    public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
        jdbcTemplate.update("UPDATE links SET last_check_time = ? WHERE url = ?", newTime, uri.toString());
    }
}
