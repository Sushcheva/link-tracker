package backend.academy.linktracker.scrapper.domain.entity.jpa;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.*;

@Entity
@Table(name = "links")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "url")
public class LinkDbEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "url", nullable = false, unique = true)
  private String url;

  @Column(name = "last_check_time")
  private OffsetDateTime lastCheckTime;

  @OneToMany(mappedBy = "link", cascade = CascadeType.ALL, orphanRemoval = true)
  private Set<SubscriptionDbEntity> subscriptions = new HashSet<>();
}
