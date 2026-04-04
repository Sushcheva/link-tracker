package backend.academy.linktracker.scrapper.service.sender;

import java.net.URI;
import java.util.List;

public interface MessageSender {
  void sendNotification(URI url, String description, List<Long> tgChatIds);
}
