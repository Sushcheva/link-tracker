package backend.academy.linktracker.scrapper.repository;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.access-type=jdbc")
class JdbcRepositoryTest extends AbstractRepositoryTest {}
