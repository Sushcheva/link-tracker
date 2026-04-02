package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.domain.entity.LinkEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.ChatDbEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.LinkDbEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.SubscriptionDbEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.SubscriptionId;
import backend.academy.linktracker.scrapper.exception.AlreadyTrackingException;
import backend.academy.linktracker.scrapper.exception.BadRequestException;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Transactional
public class JpaLinkServiceRepository implements LinkRepository {

  private final JpaChatRepository chatRepository;
  private final JpaLinkRepository linkRepository;
  private final JpaSubscriptionRepository subscriptionRepository;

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
    ChatDbEntity chat =
        chatRepository
            .findById(chatId)
            .orElseThrow(() -> new BadRequestException("Чат не зарегистрирован"));
    LinkDbEntity linkEntity =
        linkRepository
            .findByUrl(link.toString())
            .orElseGet(
                () -> {
                  LinkDbEntity newLink = new LinkDbEntity();
                  newLink.setUrl(link.toString());
                  newLink.setLastCheckTime(OffsetDateTime.now());
                  return linkRepository.save(newLink);
                });

    SubscriptionId subId = new SubscriptionId(chatId, linkEntity.getId());
    if (subscriptionRepository.existsById(subId)) {
      throw new AlreadyTrackingException("Ссылка уже отслеживается");
    }
    SubscriptionDbEntity subscription = new SubscriptionDbEntity(chat, linkEntity);
    if (tags != null) {
      subscription.getTags().addAll(tags);
    }
    subscriptionRepository.save(subscription);
  }

  @Override
  public void removeLink(long chatId, URI link) {
    linkRepository
        .findByUrl(link.toString())
        .ifPresent(
            linkEntity -> {
              SubscriptionId subId = new SubscriptionId(chatId, linkEntity.getId());
              if (subscriptionRepository.existsById(subId)) {
                subscriptionRepository.deleteById(subId);
              }
            });
  }

  @Override
  public Page<LinkEntity> getLinksEntities(long chatId, Pageable pageable) {
    return subscriptionRepository
        .findByChatId(chatId, pageable)
        .map(
            sub ->
                new LinkEntity(
                    sub.getLink().getId(),
                    URI.create(sub.getLink().getUrl()),
                    List.copyOf(sub.getTags())));
  }

  @Override
  public Page<Map.Entry<URI, OffsetDateTime>> getAllLinksWithLastUpdate(Pageable pageable) {
    return linkRepository
        .findAll(pageable)
        .map(
            l ->
                Map.entry(
                    URI.create(l.getUrl()),
                    l.getLastCheckTime() != null ? l.getLastCheckTime() : OffsetDateTime.now()));
  }

  @Override
  public Page<LinkEntity> getLinksEntities(long chatId) {
    return getLinksEntities(chatId, PageRequest.of(0, 100));
  }

  @Override
  public void addTag(long chatId, URI link, String tag) {
    linkRepository
        .findByUrl(link.toString())
        .flatMap(l -> subscriptionRepository.findByChatIdAndLinkId(chatId, l.getId()))
        .ifPresent(
            sub -> {
              sub.getTags().add(tag);
              subscriptionRepository.save(sub);
            });
  }

  @Override
  public void removeTag(long chatId, URI link, String tag) {
    linkRepository
        .findByUrl(link.toString())
        .flatMap(l -> subscriptionRepository.findByChatIdAndLinkId(chatId, l.getId()))
        .ifPresent(
            sub -> {
              sub.getTags().remove(tag);
              subscriptionRepository.save(sub);
            });
  }

  @Override
  public List<String> getTags(long chatId, URI link) {
    return linkRepository
        .findByUrl(link.toString())
        .flatMap(l -> subscriptionRepository.findByChatIdAndLinkId(chatId, l.getId()))
        .map(sub -> List.copyOf(sub.getTags()))
        .orElse(List.of());
  }

  @Override
  public List<Long> getChatsByLink(URI uri) {
    return linkRepository
        .findByUrl(uri.toString())
        .map(
            link ->
                subscriptionRepository.findByLinkId(link.getId()).stream()
                    .map(sub -> sub.getChat().getId())
                    .toList())
        .orElse(List.of());
  }

  @Override
  public List<URI> getLinks(long chatId) {
    return getLinksEntities(chatId).stream().map(LinkEntity::url).toList();
  }

  @Override
  public void updateLastCheckTime(URI uri, OffsetDateTime newTime) {
    linkRepository
        .findByUrl(uri.toString())
        .ifPresent(
            l -> {
              l.setLastCheckTime(newTime);
              linkRepository.save(l);
            });
  }
}
