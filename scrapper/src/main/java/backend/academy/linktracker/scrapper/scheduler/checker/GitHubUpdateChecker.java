package backend.academy.linktracker.scrapper.scheduler.checker;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GitHubUpdateChecker implements LinkUpdateChecker {
  private final SchedulerProperties schedulerProps;

  private final GitHubClient gitHubClient;
  private static final Pattern GITHUB_PATTERN = Pattern.compile("github\\.com/([^/]+)/([^/]+)");

  @Override
  public boolean supports(URI uri) {
    return uri.getHost() != null && uri.getHost().contains("github.com");
  }

  @Override
  @CircuitBreaker(name = "externalApiCB")
  @Retry(name = "externalApiRetry")
  public java.util.Optional<CheckResult> check(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = GITHUB_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      String owner = matcher.group(1);
      String repo = matcher.group(2);
      try {
        var response = gitHubClient.fetchRepository(owner, repo);

        if (response.updatedAt() != null && response.updatedAt().isAfter(lastCheck)) {
          String desc =
              (response.description() != null) ? response.description() : "No description provided";

          int limit = schedulerProps.getPreviewLimit();
          String preview = desc.length() > limit ? desc.substring(0, limit) + "..." : desc;
          String message =
              String.format(
                  """
                            🚀 **GitHub Update**
                            📁 Репозиторий: %s
                            👤 Автор изменений: %s
                            📝 Описание/Issue: %s
                            ⏰ Время: %s""",
                  response.name(),
                  response.owner().login(),
                  preview,
                  response.updatedAt().format(DateTimeFormatter.RFC_1123_DATE_TIME));

          return java.util.Optional.of(new CheckResult(message, response.updatedAt()));
        }
      } catch (Exception e) {
        System.err.println("GitHub error: {}" + e.getMessage());
        throw e;
      }
    }
    return java.util.Optional.empty();
  }
}
