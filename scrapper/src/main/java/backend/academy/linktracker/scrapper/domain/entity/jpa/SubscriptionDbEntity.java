package backend.academy.linktracker.scrapper.domain.entity.jpa;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
import lombok.*;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class SubscriptionDbEntity {

  @EmbeddedId private SubscriptionId id = new SubscriptionId();

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("chatId")
  @JoinColumn(name = "chat_id")
  private ChatDbEntity chat;

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("linkId")
  @JoinColumn(name = "link_id")
  private LinkDbEntity link;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "link_tags",
      joinColumns = {
        @JoinColumn(name = "subscription_chat_id", referencedColumnName = "chat_id"),
        @JoinColumn(name = "subscription_link_id", referencedColumnName = "link_id")
      })
  @Column(name = "tag_name")
  private Set<String> tags = new HashSet<>();

  public SubscriptionDbEntity(ChatDbEntity chat, LinkDbEntity link) {
    this.chat = chat;
    this.link = link;
    this.id = new SubscriptionId(chat.getId(), link.getId());
  }
}
