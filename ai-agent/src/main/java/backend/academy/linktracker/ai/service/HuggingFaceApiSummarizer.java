package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(prefix = "ai-agent.summarization", name = "mode", havingValue = "api")
@Slf4j
public class HuggingFaceApiSummarizer implements Summarizer {

  private final RestClient restClient;
  private final AiAgentProperties properties;

  public HuggingFaceApiSummarizer(
      AiAgentProperties properties, @Value("${ai-agent.api-token}") String token) {
    this.properties = properties;

    this.restClient =
        RestClient.builder()
            .baseUrl("https://api-inference.huggingface.co/models/facebook/bart-large-cnn")
            .defaultHeader("Authorization", "Bearer " + token)
            .build();
  }

  @Override
  public String summarize(String text) {
    if (text == null || text.length() <= properties.getSummarization().getThreshold()) {
      return text;
    }

    log.info("Отправка длинного текста на суммаризацию в Hugging Face API...");

    try {
      Map<String, String> requestBody = Map.of("inputs", text);
      List<Map<String, String>> response =
          restClient
              .post()
              .contentType(MediaType.APPLICATION_JSON)
              .body(requestBody)
              .retrieve()
              .body(new ParameterizedTypeReference<List<Map<String, String>>>() {});

      if (response != null && !response.isEmpty()) {
        String summary = response.get(0).get("summary_text");
        log.info("Текст успешно суммаризирован нейросетью.");
        return summary;
      }

    } catch (Exception e) {
      log.warn(
          "Не удалось вызвать Hugging Face API (возможно, исчерпан лимит). Применяем заглушку.", e);
    }

    return text.substring(0, properties.getSummarization().getThreshold()) + "...";
  }
}
