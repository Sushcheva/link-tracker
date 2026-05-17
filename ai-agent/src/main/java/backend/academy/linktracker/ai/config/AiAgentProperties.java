package backend.academy.linktracker.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {
    private Filtering filtering = new Filtering();
    private Summarization summarization = new Summarization();

    @Data
    public static class Filtering {
        private List<String> stopWords = List.of();
        private List<String> excludedAuthors = List.of();
        private int minLength = 0;
    }

    @Data
    public static class Summarization {
        private int threshold = 500;
        private String mode = "stub"; // "stub" или "api"
    }
}
