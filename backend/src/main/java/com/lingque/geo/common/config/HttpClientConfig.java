package com.lingque.geo.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * 全局 HTTP 客户端超时配置。
 *
 * <p>所有 RestTemplate 必须注入此配置，禁止使用 {@code new RestTemplate()}。
 * 默认策略：连接 5s，读取 10s（可被业务配置覆盖）。
 */
@Configuration
public class HttpClientConfig {

    private static final int DEFAULT_CONNECT_TIMEOUT_MS = 5_000;
    private static final int DEFAULT_READ_TIMEOUT_MS = 10_000;

    @Value("${lingque.http.connect-timeout-ms:5000}")
    private int connectTimeoutMs;

    @Value("${lingque.http.read-timeout-ms:10000}")
    private int readTimeoutMs;

    /**
     * 全局 RestTemplate Bean，所有业务代码应注入此实例。
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return new RestTemplate(factory);
    }

    /**
     * 全局 RestClient.Builder Bean，应用到所有注入点。
     * 每个调用方在 build() 时应设置 .requestFactory() 以携带超时配置。
     */
    @Bean
    public org.springframework.web.client.RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return org.springframework.web.client.RestClient.builder()
                .requestFactory(factory);
    }
}
