package backend.academy.linktracker.scrapper.service.sender;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.dto.bot.LinkUpdate;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
    prefix = "app",
    name = "use-queue",
    havingValue = "false",
    matchIfMissing = true)
public class HttpMessageSender implements MessageSender {

  private final BotClient botClient;

  @Override
  public void sendNotification(URI url, String message, List<Long> tgChatIds) {
    LinkUpdate update =
        new LinkUpdate()
            .id(System.currentTimeMillis())
            .url(url)
            .description(message)
            .tgChatIds(tgChatIds);

    botClient.sendUpdate(update);
  }
}
