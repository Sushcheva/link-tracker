package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.domain.entity.jpa.LinkDbEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaLinkRepository extends JpaRepository<LinkDbEntity, Long> {
  Optional<LinkDbEntity> findByUrl(String url);

  Page<LinkDbEntity> findAll(Pageable pageable);
}
