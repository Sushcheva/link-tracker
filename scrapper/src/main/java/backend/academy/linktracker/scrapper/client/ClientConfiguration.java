package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class ClientConfiguration {

  @Bean
  public GitHubClient gitHubClient(RestClient.Builder builder, GithubProperties props) {
    RestClient restClient =
        builder
            .baseUrl("https://api.github.com")
            .defaultHeader("Authorization", "Bearer " + props.getToken())
            .build();
    HttpServiceProxyFactory factory =
        HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
    return factory.createClient(GitHubClient.class);
  }

  @Bean
  public StackOverflowClient stackOverflowClient(RestClient.Builder builder) {
    RestClient restClient = builder.baseUrl("https://api.stackexchange.com/2.3").build();
    HttpServiceProxyFactory factory =
        HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
    return factory.createClient(StackOverflowClient.class);
  }

  @Bean
  public BotClient botClient(RestClient.Builder builder) {
    RestClient restClient = builder.baseUrl("http://localhost:8080").build();
    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
        .build()
        .createClient(BotClient.class);
  }
}
