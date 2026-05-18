package backend.academy.linktracker.ai.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "ai-agent")
@Getter
@Setter
public class AiAgentProperties {
  private Filtering filtering = new Filtering();
  private Summarization summarization = new Summarization();

  @Getter
  @Setter
  public static class Filtering {
    private List<String> stopWords = List.of();
    private List<String> excludedAuthors = List.of();
    private int minLength = 0;
  }

  @Getter
  @Setter
  public static class Summarization {
    private int threshold = 500;
    private String mode = "stub"; // "stub" или "api"
  }
}
