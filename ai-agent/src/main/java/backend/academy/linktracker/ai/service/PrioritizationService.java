package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PrioritizationService {

  private final AiAgentProperties properties;

  public String evaluatePriority(String text) {
    if (text == null || text.isBlank()) {
      return "LOW";
    }

    String textLower = text.toLowerCase();
    boolean hasHigh =
        properties.getPrioritization().getHighKeywords().stream()
            .map(String::toLowerCase)
            .anyMatch(textLower::contains);
    if (hasHigh) {
      return "HIGH";
    }
    boolean hasLow =
        properties.getPrioritization().getLowKeywords().stream()
            .map(String::toLowerCase)
            .anyMatch(textLower::contains);
    if (hasLow) {
      return "LOW";
    }

    return "MEDIUM";
  }

  public String maxPriority(String p1, String p2) {
    if ("HIGH".equals(p1) || "HIGH".equals(p2)) return "HIGH";
    if ("MEDIUM".equals(p1) || "MEDIUM".equals(p2)) return "MEDIUM";
    return "LOW";
  }
}
