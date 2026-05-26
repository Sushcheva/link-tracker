package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.avro.LinkUpdateEvent;
import backend.academy.linktracker.bot.service.NotificationService;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UpdatesController {

  private final NotificationService notificationService;

  @PostMapping("/updates")
  @RateLimiter(name = "publicApiLimit")
  public void postUpdate(@Valid @RequestBody LinkUpdate update) {
    LinkUpdateEvent event =
        LinkUpdateEvent.newBuilder()
            .setId(update.getId())
            .setUrl(update.getUrl().toString())
            .setDescription(update.getDescription())
            .setTgChatIds(update.getTgChatIds())
            .setAuthor(null)
            .setPriority(null)
            .build();

    notificationService.sendNotification(event);
  }
}
