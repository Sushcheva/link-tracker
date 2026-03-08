package backend.academy.linktracker.bot.configuration;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EnvConfig {

  @PostConstruct
  public void init() {
    Dotenv dotenv = Dotenv.configure().directory("./").ignoreIfMissing().load();

    dotenv
        .entries()
        .forEach(
            entry -> {
              if (System.getProperty(entry.getKey()) == null
                  && System.getenv(entry.getKey()) == null) {
                System.setProperty(entry.getKey(), entry.getValue());
              }
            });
  }
}
