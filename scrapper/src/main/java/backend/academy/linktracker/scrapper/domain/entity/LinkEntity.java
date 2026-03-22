package backend.academy.linktracker.scrapper.domain.entity;

import java.net.URI;
import java.util.List;

public record LinkEntity(Long id, URI url, List<String> tags) {
}
