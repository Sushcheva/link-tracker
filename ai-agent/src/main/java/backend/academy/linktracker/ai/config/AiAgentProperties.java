package backend.academy.linktracker.ai.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {
  private Filtering filtering = new Filtering();
  private Summarization summarization = new Summarization();
  private Prioritization prioritization = new Prioritization();
  private Grouping grouping = new Grouping();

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
    private String mode = "stub";
  }

  @Getter
  @Setter
  public static class Prioritization {
    private List<String> highKeywords = List.of("critical", "urgent", "breaking", "security");
    private List<String> lowKeywords = List.of("minor", "typo", "chore", "docs");
  }

  @Getter
  @Setter
  public static class Grouping {
    private long windowMs = 30000;
  }
}
