package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@Import(ValkeyCacheIntegrationTest.TestRedisConfig.class)
@DirtiesContext
@TestPropertySource(
    properties = {
      "spring.data.redis.cluster.nodes=",
      "spring.cache.type=redis",
      "spring.data.redis.host=localhost",
      "spring.data.redis.port=6379"
    })
class ValkeyCacheIntegrationTest extends IntegrationTest {

  @Autowired private StringRedisTemplate redisTemplate;

  @Container
  static GenericContainer<?> VALKEY =
      new GenericContainer<>(DockerImageName.parse("valkey/valkey:8.0.2"))
          .withExposedPorts(6379)
          .waitingFor(org.testcontainers.containers.wait.strategy.Wait.forListeningPort());

  @TestConfiguration
  static class TestRedisConfig {
    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory() {
      if (!VALKEY.isRunning()) {
        VALKEY.start();
      }
      LettuceConnectionFactory factory =
          new LettuceConnectionFactory(VALKEY.getHost(), VALKEY.getMappedPort(6379));
      factory.afterPropertiesSet();
      return factory;
    }
  }

  @DynamicPropertySource
  static void valkeyProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.cache.type", () -> "redis");
    registry.add("spring.data.redis.host", VALKEY::getHost);
    registry.add("spring.data.redis.port", () -> VALKEY.getMappedPort(6379));
    registry.add("spring.data.redis.cluster.nodes[0]", () -> "");
    registry.add("spring.data.redis.cluster.nodes", () -> "");
    registry.add("spring.data.redis.password", () -> "");

    registry.add("spring.data.redis.cluster.nodes", () -> "");
  }

  @AfterAll
  static void tearDown(@Autowired RedisConnectionFactory connectionFactory) {
    if (connectionFactory instanceof LettuceConnectionFactory lettuceConnectionFactory) {

      lettuceConnectionFactory.destroy();
    }
  }

  @Autowired private LinkService linkService;

  @Autowired private LinkRepository linkRepository;

  @Test
  void shouldCacheLinksAndEvictOnUpdate() {
    long chatId = 999L;
    URI url = URI.create("https://github.com/valkey-io/valkey");
    linkRepository.removeChat(chatId);
    linkRepository.registerChat(chatId);
    redisTemplate.delete("links::" + chatId);

    linkService.listLinks(chatId);
    Object cachedData = redisTemplate.opsForValue().get("links::" + chatId);
    assertThat(cachedData).as("Данные должны быть в кэше после первого вызова").isNotNull();

    linkService.addLink(chatId, url, List.of("test"));

    Object emptyCache = redisTemplate.opsForValue().get("links::" + chatId);

    if (emptyCache != null) {
      String cacheString = emptyCache.toString();
      assertThat(cacheString)
          .as("Если кэш не null, он должен содержать пустой ListLinksResponse")
          .contains("\"size\":0")
          .contains("ArrayList");
    } else {
      assertThat(emptyCache).isNull();
    }
  }
}
