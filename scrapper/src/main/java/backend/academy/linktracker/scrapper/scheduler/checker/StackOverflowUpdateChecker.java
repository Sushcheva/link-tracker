package backend.academy.linktracker.scrapper.scheduler.checker;

import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StackOverflowUpdateChecker implements LinkUpdateChecker {
  private final StackOverflowClient client;
  private static final Pattern SO_PATTERN = Pattern.compile("stackoverflow\\.com/questions/(\\d+)");

  @Override
  public boolean supports(URI uri) {
    return uri.getHost() != null && uri.getHost().contains("stackoverflow.com");
  }

  @Override
  public OffsetDateTime check(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = SO_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      long questionId = Long.parseLong(matcher.group(1));
      try {
        var response = client.fetchQuestion(questionId);
        if (response.items() != null && !response.items().isEmpty()) {
          OffsetDateTime lastActivity = response.items().get(0).lastActivityDate();
          return lastActivity.isAfter(lastCheck) ? lastActivity : null;
        }
      } catch (Exception e) {
        return null;
      }
    }
    return null;
  }
}
