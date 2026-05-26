package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.config.AiAgentProperties;
import backend.academy.linktracker.avro.LinkUpdateEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AiAgentUnitTests {

  private UpdateFilterService filterService;
  private PrioritizationService prioritizationService;
  private UpdateGroupingService groupingService;

  @BeforeEach
  void setUp() {
    AiAgentProperties props = new AiAgentProperties();
    props.getFiltering().setStopWords(List.of("spam", "ads"));
    props.getFiltering().setExcludedAuthors(List.of("bot-user"));
    props.getFiltering().setMinLength(20);
    props.getPrioritization().setHighKeywords(List.of("critical", "security"));
    props.getPrioritization().setLowKeywords(List.of("minor", "typo"));
    props.getGrouping().setWindowMs(50);
    filterService = new UpdateFilterService(props);
    prioritizationService = new PrioritizationService(props);
    groupingService = new UpdateGroupingService(props, prioritizationService);
  }

  @Nested
  class FilteringTests {

    @Test
    void shouldPassValidUpdate() {
      String validText = "This is a very long and clean description without any bad words.";
      boolean result = filterService.isEligible(validText, "regular-user");
      assertThat(result).isTrue();
    }

    @Test
    void shouldFilterStopWords() {
      String spamText = "Check out these amazing ads inside the text!";
      boolean result = filterService.isEligible(spamText, "regular-user");
      assertThat(result).isFalse();
    }

    @Test
    void shouldFilterExcludedAuthor() {
      String validText = "This is a very long and clean description without any bad words.";
      boolean result = filterService.isEligible(validText, "bot-user");
      assertThat(result).isFalse();
    }

    @Test
    void shouldFilterShortText() {
      String shortText = "Too short";
      boolean result = filterService.isEligible(shortText, "regular-user");
      assertThat(result).isFalse();
    }
  }

  @Nested
  class PrioritizationTests {

    @Test
    void shouldPrioritizeAsHigh() {
      String text = "Fixing a critical security vulnerability in code.";
      assertThat(prioritizationService.evaluatePriority(text)).isEqualTo("HIGH");
    }

    @Test
    void shouldPrioritizeAsMedium() {
      String text = "Regular feature update and internal improvements.";
      assertThat(prioritizationService.evaluatePriority(text)).isEqualTo("MEDIUM");
    }

    @Test
    void shouldPrioritizeAsLow() {
      String text = "Fixed a small typo in documentation.";
      assertThat(prioritizationService.evaluatePriority(text)).isEqualTo("LOW");
    }
  }

  @Nested
  class GroupingTests {

    @Test
    void shouldGroupMultipleUpdatesIntoNumberedList() throws InterruptedException {
      LinkUpdateEvent ev1 = createTestEvent(1L, "First update text");
      LinkUpdateEvent ev2 = createTestEvent(2L, "Second critical update text");

      AtomicReference<LinkUpdateEvent> resultRef = new AtomicReference<>();

      groupingService.addEvent(ev1, resultRef::set);
      groupingService.addEvent(ev2, resultRef::set);
      Thread.sleep(150);

      LinkUpdateEvent result = resultRef.get();
      assertThat(result).isNotNull();
      assertThat(result.getTgChatIds()).containsExactly(111L);

      String desc = result.getDescription().toString();
      assertThat(desc).contains("1. First update text").contains("2. Second critical update text");
    }

    @Test
    void shouldNotGroupSingleUpdate() throws InterruptedException {
      LinkUpdateEvent ev = createTestEvent(1L, "Just a single text string");

      AtomicReference<LinkUpdateEvent> resultRef = new AtomicReference<>();
      groupingService.addEvent(ev, resultRef::set);

      Thread.sleep(150);

      LinkUpdateEvent result = resultRef.get();
      assertThat(result).isNotNull();
      assertThat(result.getDescription().toString()).isEqualTo("Just a single text string");
    }
  }

  private LinkUpdateEvent createTestEvent(long id, String desc) {
    return LinkUpdateEvent.newBuilder()
        .setId(id)
        .setUrl("https://github.com")
        .setDescription(desc)
        .setTgChatIds(List.of(111L))
        .build();
  }
}
