package backend.academy.linktracker.scrapper.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface StackOverflowClient {

  @GetExchange("/questions/{id}?site=stackoverflow")
  StackOverflowResponse fetchQuestion(@PathVariable("id") Long id);

  @GetExchange(
      "/questions/{id}/answers?order=desc&sort=activity&site=stackoverflow&filter=withbody")
  AnswersResponse fetchAnswers(@PathVariable("id") Long id);

  record StackOverflowResponse(List<Item> items) {
    public record Item(
        @JsonProperty("last_activity_date") OffsetDateTime lastActivityDate,
        String title,
        Owner owner) {}

    public record Owner(@JsonProperty("display_name") String displayName) {}
  }

  record AnswersResponse(List<AnswerItem> items) {
    public record AnswerItem(
        @JsonProperty("creation_date") OffsetDateTime creationDate, String body, Owner owner) {}

    public record Owner(@JsonProperty("display_name") String displayName) {}
  }
}
