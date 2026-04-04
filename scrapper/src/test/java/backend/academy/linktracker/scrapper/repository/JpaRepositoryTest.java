package backend.academy.linktracker.scrapper.repository;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.access-type=jpa")
class JpaRepositoryTest extends AbstractRepositoryTest {}
