package backend.academy.linktracker.scrapper;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.scheduler.checker.GitHubUpdateChecker;
import backend.academy.linktracker.scrapper.service.sender.FallbackMessageSender;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

class HighLoadresilienceTest extends IntegrationTest {

  private static final WireMockServer wireMockServer =
      new WireMockServer(WireMockConfiguration.wireMockConfig().port(8089));

  @Autowired private GitHubUpdateChecker gitHubChecker;

  @Autowired private CircuitBreakerRegistry cbRegistry;

  @Autowired private FallbackMessageSender fallbackSender;

  @Autowired private WebApplicationContext context;

  private MockMvc mockMvc;

  @BeforeAll
  static void startWireMock() {
    wireMockServer.start();
    WireMock.configureFor("localhost", wireMockServer.port());
  }

  @AfterAll
  static void stopWireMock() {
    wireMockServer.stop();
  }

  @BeforeEach
  void setUp() {
    this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    cbRegistry.circuitBreaker("externalApiCB").reset();
    wireMockServer.resetAll();
  }

  @DynamicPropertySource
  static void overrideUrls(DynamicPropertyRegistry registry) {
    String wmUrl = "http://localhost:" + wireMockServer.port();
    registry.add("app.external-api.github-url", () -> wmUrl);
    registry.add("app.external-api.bot-url", () -> wmUrl);
  }

  @Test
  void tc2_1_retryOn5xx() {
    stubFor(
        get(urlMatching("/repos/.*"))
            .inScenario("Retry")
            .whenScenarioStateIs(Scenario.STARTED)
            .willReturn(aResponse().withStatus(500))
            .willSetStateTo("F1"));

    stubFor(
        get(urlMatching("/repos/.*"))
            .inScenario("Retry")
            .whenScenarioStateIs("F1")
            .willReturn(
                aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withBody(
                        "{\"updated_at\":\"2026-01-01T00:00:00Z\", \"name\":\"n\", \"owner\":{\"login\":\"l\"}}")));

    var result = gitHubChecker.check(URI.create("https://github.com/u/r"), OffsetDateTime.MIN);

    assertThat(result).isPresent();
    verify(2, getRequestedFor(urlMatching("/repos/.*")));
  }

  @Test
  void shouldOpenCircuitBreakerAfterMultipleFailures() {
    stubFor(get(urlMatching("/repos/.*")).willReturn(aResponse().withStatus(500)));

    for (int i = 0; i < 10; i++) {
      try {
        gitHubChecker.check(URI.create("https://github.com/u/r"), OffsetDateTime.now());
      } catch (Exception ignored) {
      }
    }

    assertThatThrownBy(
            () -> gitHubChecker.check(URI.create("https://github.com/u/r"), OffsetDateTime.now()))
        .hasMessageContaining("is OPEN");
  }

  @Test
  void shouldEnforceRateLimiting() throws Exception {
    for (int i = 0; i < 10; i++) {
      mockMvc.perform(post("/tg-chat/1")).andExpect(status().isOk());
    }

    assertThatThrownBy(() -> mockMvc.perform(post("/tg-chat/1")))
        .hasCauseInstanceOf(io.github.resilience4j.ratelimiter.RequestNotPermitted.class);
  }

  @Test
  void tc5_1_shouldFallbackToKafka() {
    stubFor(WireMock.post(urlEqualTo("/updates")).willReturn(aResponse().withStatus(500)));

    Map<String, Object> props = new HashMap<>();
    props.put(
        ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
        TestcontainersConfiguration.KAFKA.getBootstrapServers());
    props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group");
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);

    Consumer<String, byte[]> consumer =
        new DefaultKafkaConsumerFactory<String, byte[]>(props).createConsumer();
    consumer.subscribe(Collections.singleton("link.raw-updates"));

    fallbackSender.sendNotification(URI.create("http://test.com"), "Update", List.of(1L));

    var records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));
    assertThat(records).isNotEmpty();
    consumer.close();
  }
}
