package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.scheduler")
@Validated
@Getter
@Setter
public class SchedulerProperties {
  private boolean enable;
  private Duration interval;
  private int batchSize = 50;
  private int threads = 4;
  private int previewLimit = 200;
}
