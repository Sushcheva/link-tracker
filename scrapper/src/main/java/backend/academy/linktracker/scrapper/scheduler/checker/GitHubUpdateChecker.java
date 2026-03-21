package backend.academy.linktracker.scrapper.scheduler.checker;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GitHubUpdateChecker implements LinkUpdateChecker {

  private final GitHubClient gitHubClient;
  private static final Pattern GITHUB_PATTERN = Pattern.compile("github\\.com/([^/]+)/([^/]+)");

  @Override
  public boolean supports(URI uri) {
    return uri.getHost() != null && uri.getHost().contains("github.com");
  }

  @Override
  public OffsetDateTime check(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = GITHUB_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      String owner = matcher.group(1);
      String repo = matcher.group(2);
      try {
        var response = gitHubClient.fetchRepository(owner, repo);
        if (response.updatedAt() != null && response.updatedAt().isAfter(lastCheck)) {
          return response.updatedAt();
        }
      } catch (Exception e) {
        return null;
      }
    }
    return null;
  }
}
