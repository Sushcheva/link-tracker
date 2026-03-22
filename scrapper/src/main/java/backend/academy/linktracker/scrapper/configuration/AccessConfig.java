package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.jdbc.JdbcLinkRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaChatRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaLinkRepository;
import backend.academy.linktracker.scrapper.repository.jpa.JpaLinkServiceRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class AccessConfig {

    @Bean
    @ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "jdbc")
    public LinkRepository jdbcLinkRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcLinkRepository(jdbcTemplate);
    }

    @Bean
    @ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "jpa")
    public LinkRepository jpaLinkRepository(JpaChatRepository chatRepo, JpaLinkRepository linkRepo) {
        return new JpaLinkServiceRepository(chatRepo, linkRepo);
    }
}
