package backend.academy.linktracker.scrapper.scheduler.checker;

import java.net.URI;
import java.time.OffsetDateTime;

public interface LinkUpdateChecker {
  boolean supports(URI uri);

  OffsetDateTime check(URI uri, OffsetDateTime lastCheck);
}
