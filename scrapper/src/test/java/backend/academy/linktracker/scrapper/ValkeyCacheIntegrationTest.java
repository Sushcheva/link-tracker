package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.configuration.CacheConfig;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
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
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@Import({CacheConfig.class, ValkeyCacheIntegrationTest.TestRedisConfig.class})
class ValkeyCacheIntegrationTest extends IntegrationTest {

  @Autowired private RedisTemplate<String, ListLinksResponse> redisTemplate;

  @Autowired private LinkService linkService;

  @Autowired private LinkRepository linkRepository;

  @Container
  static GenericContainer<?> VALKEY =
      new GenericContainer<>(DockerImageName.parse("valkey/valkey:8.0.2")).withExposedPorts(6379);

  @DynamicPropertySource
  static void valkeyProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.cache.type", () -> "redis");
    registry.add("spring.data.redis.host", VALKEY::getHost);
    registry.add("spring.data.redis.port", () -> VALKEY.getMappedPort(6379));
    registry.add("spring.data.redis.cluster.nodes", () -> "");
  }

  @TestConfiguration
  static class TestRedisConfig {
    @Bean
    @Primary
    public RedisConnectionFactory redisConnectionFactory() {
      LettuceConnectionFactory factory =
          new LettuceConnectionFactory(VALKEY.getHost(), VALKEY.getMappedPort(6379));
      factory.afterPropertiesSet();
      return factory;
    }
  }

  @AfterAll
  static void tearDown(@Autowired RedisConnectionFactory connectionFactory) {
    if (connectionFactory instanceof LettuceConnectionFactory lettuceConnectionFactory) {
      lettuceConnectionFactory.destroy();
    }
  }

  @Test
  void shouldCacheLinksAndEvictOnUpdate() {
    long chatId = 999L;
    URI url = URI.create("https://github.com/valkey-io/valkey");
    linkRepository.removeChat(chatId);
    linkRepository.registerChat(chatId);
    redisTemplate.delete("links::" + chatId);
    linkService.listLinks(chatId);
    ListLinksResponse cachedData = redisTemplate.opsForValue().get("links::" + chatId);
    assertThat(cachedData).as("Данные должны быть в кэше после первого вызова").isNotNull();
    linkService.addLink(chatId, url, List.of("test"));
    ListLinksResponse emptyCache = redisTemplate.opsForValue().get("links::" + chatId);
    assertThat(emptyCache).isNull();
  }
}
