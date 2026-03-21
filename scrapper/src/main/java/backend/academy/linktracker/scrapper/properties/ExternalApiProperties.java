package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.external-api", ignoreUnknownFields = false)
public class ExternalApiProperties {
  @NotEmpty private String githubUrl;

  @NotEmpty private String stackoverflowUrl;

  @NotEmpty private String botUrl;
}
