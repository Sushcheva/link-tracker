package backend.academy.linktracker.scrapper.domain.entity.jpa;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
  @JoinColumn(name = "chat_id")
  private ChatDbEntity chat;

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("linkId")
  @JoinColumn(name = "link_id")
  private LinkDbEntity link;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "tags", columnDefinition = "jsonb")
  private List<String> tags = new ArrayList<>();

  public SubscriptionDbEntity(ChatDbEntity chat, LinkDbEntity link) {
    this.chat = chat;
    this.link = link;
    this.id = new SubscriptionId(chat.getId(), link.getId());
  }
}
