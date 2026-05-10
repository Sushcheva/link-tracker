package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.ExternalApiProperties;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@RequiredArgsConstructor
public class ClientConfiguration {

  private final ExternalApiProperties apiProps;

  private ClientHttpRequestFactory clientHttpRequestFactory() {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(2000);
    factory.setReadTimeout(2000);
    return factory;
  }

  @Bean
  public GitHubClient gitHubClient(RestClient.Builder builder, GithubProperties githubAuth) {
    RestClient restClient =
        builder
            .requestFactory(clientHttpRequestFactory())
            .baseUrl(apiProps.getGithubUrl())
            .defaultHeader("Authorization", "Bearer " + githubAuth.getToken())
            .build();

    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
        .build()
        .createClient(GitHubClient.class);
  }

  @Bean
  public StackOverflowClient stackOverflowClient(RestClient.Builder builder) {
    RestClient restClient =
        builder
            .requestFactory(clientHttpRequestFactory())
            .baseUrl(apiProps.getStackoverflowUrl())
            .build();

    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
        .build()
        .createClient(StackOverflowClient.class);
  }

  @Bean
  public BotClient botClient(RestClient.Builder builder) {
    RestClient restClient =
        builder.requestFactory(clientHttpRequestFactory()).baseUrl(apiProps.getBotUrl()).build();

    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
        .build()
        .createClient(BotClient.class);
  }
}
