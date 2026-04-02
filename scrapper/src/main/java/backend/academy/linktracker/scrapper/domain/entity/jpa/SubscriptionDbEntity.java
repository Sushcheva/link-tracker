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

  @EmbeddedId private SubscriptionId id;

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("chatId")
  @JoinColumn(name = "chat_id", nullable = false, insertable = false, updatable = false)
  private ChatDbEntity chat;

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("linkId")
  @JoinColumn(name = "link_id", nullable = false, insertable = false, updatable = false)
  private LinkDbEntity link;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "link_tags",
      joinColumns = {
        @JoinColumn(
            name = "subscription_chat_id",
            referencedColumnName = "chat_id",
            nullable = false),
        @JoinColumn(
            name = "subscription_link_id",
            referencedColumnName = "link_id",
            nullable = false)
      })
  @Column(name = "tag_name", nullable = false)
  private Set<String> tags = new HashSet<>();

  public SubscriptionDbEntity(ChatDbEntity chat, LinkDbEntity link) {
    this.chat = chat;
    this.link = link;
    this.id = new SubscriptionId(chat.getId(), link.getId());
  }
}
