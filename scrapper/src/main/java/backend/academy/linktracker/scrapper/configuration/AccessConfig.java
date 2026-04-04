package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.jdbc.JdbcLinkRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaChatRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaLinkRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaLinkServiceRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaSubscriptionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AccessConfig {

  @Bean
  @ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "jdbc")
  public LinkRepository jdbcLinkRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    JdbcClient jdbcClient = JdbcClient.create(jdbcTemplate);
    return new JdbcLinkRepository(jdbcClient, objectMapper);
  }

  @Bean
  @ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "jpa")
  public LinkRepository jpaLinkService(
      JpaChatRepository chatRepo, JpaLinkRepository linkRepo, JpaSubscriptionRepository subRepo) {
    return new JpaLinkServiceRepository(chatRepo, linkRepo, subRepo);
  }
}
