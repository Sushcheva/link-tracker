package backend.academy.linktracker.scrapper.domain.entity.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class SubscriptionId implements Serializable {
  @Column(name = "chat_id", nullable = false, updatable = false)
  private Long chatId;

  @Column(name = "link_id", nullable = false, updatable = false)
  private Long linkId;
}
