package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.domain.entity.jpa.SubscriptionDbEntity;
import backend.academy.linktracker.scrapper.domain.entity.jpa.SubscriptionId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JpaSubscriptionRepository
    extends JpaRepository<SubscriptionDbEntity, SubscriptionId> {
  @Query(
      "SELECT s FROM SubscriptionDbEntity s JOIN FETCH s.link JOIN FETCH s.chat WHERE s.chat.id = :chatId")
  Page<SubscriptionDbEntity> findByChatId(Long chatId, Pageable pageable);

  Optional<SubscriptionDbEntity> findByChatIdAndLinkId(Long chatId, Long linkId);

  @Query("SELECT s FROM SubscriptionDbEntity s JOIN FETCH s.chat WHERE s.link.id = :linkId")
  List<SubscriptionDbEntity> findByLinkId(Long linkId);
}
