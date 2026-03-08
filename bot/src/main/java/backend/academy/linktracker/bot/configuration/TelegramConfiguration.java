package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class TelegramConfiguration {
  @Bean
  public ScrapperClient scrapperClient(
      RestClient.Builder builder,
      @Value("${app.scrapper-url:http://localhost:8080}") String baseUrl // Добавь @Value
      ) {
    RestClient restClient = builder.baseUrl(baseUrl).build(); // Используй переменную!
    HttpServiceProxyFactory factory =
        HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
    return factory.createClient(ScrapperClient.class);
  }

  @Bean
  public TelegramBot telegramBot(TelegramProperties properties) {

    TelegramBot.Builder builder = new TelegramBot.Builder(properties.getToken());

    if (properties.getUrl() != null && !properties.getUrl().contains("api.telegram.org")) {
      builder.apiUrl(properties.getUrl());
    }

    builder.updateListenerSleep(properties.getUpdateListenerSleep().toMillis());

    if (properties.isDebug()) {
      builder.debug();
    }

    return builder.build();
  }
}
