package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.domain.entity.jpa.ChatDbEntity;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.time.OffsetDateTime;
import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.LinkDbEntity;
import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.jdbc.core.JdbcTemplate;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;



@Repository
@RequiredArgsConstructor
@Transactional
public class JpaLinkServiceRepository implements LinkRepository {

    private final JpaChatRepository chatRepository;
    private final JpaLinkRepository linkRepository;

    @Override
    public void registerChat(long chatId) {
        if (!chatRepository.existsById(chatId)) {
            ChatDbEntity chat = new ChatDbEntity();
            chat.setId(chatId);
            chat.setRegisteredAt(OffsetDateTime.now());
            chatRepository.save(chat);
        }
    }

    @Override
    public void removeChat(long chatId) {
        chatRepository.deleteById(chatId);
    }

    @Override
    public boolean isChatRegistered(long chatId) {
        return chatRepository.existsById(chatId);
    }

    @Override
    public void addLink(long chatId, URI link, List<String> tags) {
        ChatDbEntity chat = chatRepository.findById(chatId)
            .orElseThrow(() -> new BadRequestException("Чат не зарегистрирован"));

        LinkDbEntity linkEntity = linkRepository.findByUrl(link.toString())
            .orElseGet(() -> {
                LinkDbEntity newLink = new LinkDbEntity();
                newLink.setUrl(link.toString());
                newLink.setLastCheckTime(OffsetDateTime.now());
                return linkRepository.save(newLink);
            });

        if (chat.getLinks().contains(linkEntity)) {
            throw new AlreadyTrackingException("Ссылка уже отслеживается");
        }

        chat.getLinks().add(linkEntity);
        chatRepository.save(chat);
    }

    @Override
    public void removeLink(long chatId, URI link) {
        ChatDbEntity chat = chatRepository.findById(chatId)
            .orElseThrow(() -> new BadRequestException("Чат не найден"));

        linkRepository.findByUrl(link.toString()).ifPresent(linkEntity -> {
            chat.getLinks().remove(linkEntity);
            chatRepository.save(chat);
        });
    }

    @Override
    public List<LinkEntity> getLinksEntities(long chatId) {
        return chatRepository.findById(chatId)
            .map(chat -> chat.getLinks().stream()
                .map(l -> new LinkEntity(l.getId(), URI.create(l.getUrl()), List.of()))
                .toList())
            .orElse(List.of());
    }

    @Override
    public List<URI> getLinks(long chatId) {
        return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
    }

    @Override
    public List<Long> getChatsByLink(URI uri) {
        return linkRepository.findByUrl(uri.toString())
            .map(link -> chatRepository.findAll().stream()
                .filter(c -> c.getLinks().contains(link))
                .map(ChatDbEntity::getId)
                .toList())
            .orElse(List.of());
    }

    @Override
    public Map<URI, OffsetDateTime> getAllLinksWithLastUpdate() {
        return linkRepository.findAll().stream()
            .collect(Collectors.toMap(
                l -> URI.create(l.getUrl()),
                l -> l.getLastCheckTime() != null ? l.getLastCheckTime() : OffsetDateTime.now()
            ));
    }

    @Override
    public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
        linkRepository.findByUrl(uri.toString()).ifPresent(l -> {
            l.setLastCheckTime(newTime);
            linkRepository.save(l);
        });
    }
}
