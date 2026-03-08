package backend.academy.linktracker.scrapper.client;

import java.time.OffsetDateTime;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface GitHubClient {

  @GetExchange("/repos/{owner}/{repo}")
  GitHubResponse fetchRepository(String owner, String repo);

  record GitHubResponse(String name, OffsetDateTime updatedAt) {}
}
