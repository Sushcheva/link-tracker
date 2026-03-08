package backend.academy.linktracker.scrapper.client;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface StackOverflowClient {

  @GetExchange("/questions/{id}?site=stackoverflow")
  StackOverflowResponse fetchQuestion(Long id);

  record StackOverflowResponse(List<Item> items) {
    public record Item(OffsetDateTime lastActivityDate) {}
  }
}
