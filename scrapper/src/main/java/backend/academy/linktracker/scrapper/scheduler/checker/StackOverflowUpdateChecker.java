package backend.academy.linktracker.scrapper.scheduler.checker;

import backend.academy.linktracker.scrapper.client.StackOverflowClient;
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
public class StackOverflowUpdateChecker implements LinkUpdateChecker {
  private final StackOverflowClient client;
  private final SchedulerProperties schedulerProps;
  private static final Pattern SO_PATTERN = Pattern.compile("stackoverflow\\.com/questions/(\\d+)");

  @Override
  public boolean supports(URI uri) {
    return uri.getHost() != null && uri.getHost().contains("stackoverflow.com");
  }

  @Override
  @CircuitBreaker(name = "externalApiCB")
  @Retry(name = "externalApiRetry")
  public java.util.Optional<CheckResult> check(URI uri, OffsetDateTime lastCheck) {
    Matcher matcher = SO_PATTERN.matcher(uri.toString());
    if (matcher.find()) {
      long questionId = Long.parseLong(matcher.group(1));
      var qResp = client.fetchQuestion(questionId);
      if (qResp.items() == null || qResp.items().isEmpty()) return java.util.Optional.empty();

      var question = qResp.items().getFirst();
      if (question.lastActivityDate().isAfter(lastCheck)) {

        var aResp = client.fetchAnswers(questionId);
        String activityDetail = "Зафиксирована новая активность";

        if (aResp.items() != null && !aResp.items().isEmpty()) {
          var lastAnswer = aResp.items().getFirst();
          String plainText = lastAnswer.body().replaceAll("<[^>]*>", "").strip();
          int limit = schedulerProps.getPreviewLimit();
          String preview =
              plainText.length() > limit ? plainText.substring(0, limit) + "..." : plainText;

          activityDetail =
              String.format(
                  "💬 Новый ответ от %s:\n\"%s\"", lastAnswer.owner().displayName(), preview);
        }

        String message =
            String.format(
                """
                            💡 **StackOverflow Update**
                            ❓ Вопрос: %s
                            %s
                            📅 Дата: %s""",
                question.title(),
                activityDetail,
                question.lastActivityDate().format(DateTimeFormatter.ISO_LOCAL_DATE));

        return java.util.Optional.of(new CheckResult(message, question.lastActivityDate()));
      }
    }
    return java.util.Optional.empty();
  }
}
