package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateFilterService {

    private final AiAgentProperties properties;

    public boolean isEligible(String description, String author) {
        if (description == null || description.isBlank()) {
            return false;
        }

        // FR-4: Минимальная длина текста
        if (description.length() < properties.getFiltering().getMinLength()) {
            return false;
        }

        // FR-3: Исключенные авторы
        if (author != null
            && properties.getFiltering().getExcludedAuthors() != null
            && properties.getFiltering().getExcludedAuthors().contains(author)) {
            return false;
        }

        // FR-2: Стоп-слова
        if (properties.getFiltering().getStopWords() == null || properties.getFiltering().getStopWords().isEmpty()) {
            return true;
        }

        String textLower = description.toLowerCase();
        return properties.getFiltering().getStopWords().stream()
            .filter(word -> word != null && !word.isBlank())
            .map(String::toLowerCase)
            .noneMatch(textLower::contains);
    }
}
