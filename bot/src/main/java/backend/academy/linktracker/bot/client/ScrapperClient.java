package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.scrapper.dto.*; // Используем DTO из контракта
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange
public interface ScrapperClient {

  @PostExchange("/tg-chat/{id}")
  void registerChat(@PathVariable("id") Long id);

  @GetExchange("/links")
  ListLinksResponse getLinks(@RequestHeader("Tg-Chat-Id") Long tgChatId);

  @PostExchange("/links")
  LinkResponse addLink(
      @RequestHeader("Tg-Chat-Id") Long tgChatId, @RequestBody AddLinkRequest request);

  @DeleteExchange("/links")
  LinkResponse removeLink(
      @RequestHeader("Tg-Chat-Id") Long tgChatId, @RequestBody RemoveLinkRequest request);
}
