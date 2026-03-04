package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.TelegramProperties;
import com.pengrad.telegrambot.TelegramBot;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TelegramConfiguration {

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
