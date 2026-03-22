package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.domain.entity.jpa.LinkDbEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface JpaLinkRepository extends JpaRepository<LinkDbEntity, Long> {
    Optional<LinkDbEntity> findByUrl(String url);
}
