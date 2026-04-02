package backend.academy.linktracker.scrapper.domain.entity.jpa;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.*;

@Entity
@Table(name = "chats")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChatDbEntity {
  @Id
  @Column(name = "chat_id", nullable = false, updatable = false)
  private Long id;

  @Column(name = "registered_at", nullable = false, updatable = false)
  private OffsetDateTime registeredAt;

  @OneToMany(mappedBy = "chat", cascade = CascadeType.ALL, orphanRemoval = true)
  private Set<SubscriptionDbEntity> subscriptions = new HashSet<>();
}
