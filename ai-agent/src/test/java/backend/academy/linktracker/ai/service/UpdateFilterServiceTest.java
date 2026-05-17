package backend.academy.linktracker.ai.service;


import backend.academy.linktracker.ai.config.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class UpdateFilterServiceTest {

    private UpdateFilterService filterService;

    @BeforeEach
    void setUp() {
        AiAgentProperties props = new AiAgentProperties();

        // Настраиваем тестовые фильтры
        props.getFiltering().setStopWords(List.of("spam", "ads"));
        props.getFiltering().setExcludedAuthors(List.of("bot-user"));
        props.getFiltering().setMinLength(20);

        filterService = new UpdateFilterService(props);
    }

    @Test
    void shouldPassValidUpdate() { // TC-2.4
        String validText = "This is a very long and clean description without any bad words.";
        boolean result = filterService.isEligible(validText, "regular-user");
        assertThat(result).isTrue();
    }

    @Test
    void shouldFilterStopWords() { // TC-2.1
        String spamText = "Check out these amazing ads inside the text!";
        boolean result = filterService.isEligible(spamText, "regular-user");
        assertThat(result).isFalse();
    }

    @Test
    void shouldFilterExcludedAuthor() { // TC-2.2
        String validText = "This is a very long and clean description without any bad words.";
        boolean result = filterService.isEligible(validText, "bot-user");
        assertThat(result).isFalse();
    }

    @Test
    void shouldFilterShortText() { // TC-2.3
        String shortText = "Too short";
        boolean result = filterService.isEligible(shortText, "regular-user");
        assertThat(result).isFalse();
    }
}
