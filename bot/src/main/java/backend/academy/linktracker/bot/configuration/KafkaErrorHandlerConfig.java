package backend.academy.linktracker.bot.configuration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@Configuration
public class KafkaErrorHandlerConfig {
    @Value("${app.telegram.kafka.retry-attempts:3}")
    private int retryAttempts;

    @Value("${app.telegram.kafka.retry-interval:2s}")
    private String retryInterval;

    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        log.info("🛠 Настройка Kafka Error Handler: попыток {}, интервал {}", retryAttempts, retryInterval);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template);

        long intervalMs = parseInterval(retryInterval);
        FixedBackOff backOff = new FixedBackOff(intervalMs, retryAttempts);
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);

        errorHandler.addNotRetryableExceptions(jakarta.validation.ValidationException.class);
        errorHandler.addNotRetryableExceptions(org.springframework.messaging.converter.MessageConversionException.class);
        errorHandler.addNotRetryableExceptions(org.springframework.kafka.support.serializer.DeserializationException.class);

        return errorHandler;
    }
    private long parseInterval(String interval) {
        try {
            return Long.parseLong(interval.replace("s", "")) * 1000;
        } catch (Exception e) {
            return 2000L;
        }
    }
}
