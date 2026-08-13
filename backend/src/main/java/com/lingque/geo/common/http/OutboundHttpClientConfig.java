package com.lingque.geo.common.http;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/** Central timeout policy for synchronous outbound HTTP calls. */
@Configuration
public class OutboundHttpClientConfig {

  @Bean
  RestClientCustomizer outboundRestClientCustomizer(
      @Value("${lingque.http.connect-timeout:10s}") Duration connectTimeout,
      @Value("${lingque.http.read-timeout:10s}") Duration readTimeout) {
    return builder -> builder.requestFactory(requestFactory(connectTimeout, readTimeout));
  }

  @Bean
  RestTemplate outboundRestTemplate(
      RestTemplateBuilder builder,
      @Value("${lingque.http.connect-timeout:10s}") Duration connectTimeout,
      @Value("${lingque.http.read-timeout:10s}") Duration readTimeout) {
    return builder
        .connectTimeout(connectTimeout)
        .readTimeout(readTimeout)
        .build();
  }

  private static SimpleClientHttpRequestFactory requestFactory(Duration connectTimeout,
                                                               Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(connectTimeout);
    factory.setReadTimeout(readTimeout);
    return factory;
  }
}
