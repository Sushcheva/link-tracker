package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "ai-agent.summarization", name = "mode", havingValue = "stub")
public class StubSummarizer implements Summarizer {
    private final AiAgentProperties properties;

    public StubSummarizer(AiAgentProperties properties) {
        this.properties = properties;
    }

    @Override
    public String summarize(String text) {
        if (text == null) {
            return "";
        }

        int threshold = properties.getSummarization().getThreshold();
        if (text.length() <= threshold) {
            return text;
        }
        return text.substring(0, threshold) + "...";
    }
}
