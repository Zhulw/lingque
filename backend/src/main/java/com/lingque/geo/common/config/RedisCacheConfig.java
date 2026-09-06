package com.lingque.geo.common.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis 缓存配置（二级缓存）。
 *
 * <p>启用 Spring Cache 抽象，Redis 作为分布式共享缓存。
 * 本地 Caffeine 由 CaffeineCacheConfig 提供（自动组合为二级缓存）。
 */
@Configuration
@EnableCaching
public class RedisCacheConfig {

    private static final org.slf4j.Logger logger =
            org.slf4j.LoggerFactory.getLogger(RedisCacheConfig.class);

    public static final String CACHE_BRAND_PROFILE = "brand-profile";
    public static final String CACHE_TENANT_INFO   = "tenant-info";
    public static final String CACHE_MEDIA_LIST    = "media-list";
    public static final String CACHE_PLATFORM_LIST = "platform-list";

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(15);
    private static final Duration SHORT_TTL    = Duration.ofMinutes(5);

    @Bean
    @Primary
    public CacheManager cacheManager(RedisConnectionFactory factory, ObjectMapper applicationObjectMapper) {
        // 缓存 DTO 含 OffsetDateTime/LocalDateTime。应用层的 Jackson 配置不能
        // 直接复用到 Redis，否则不同 Boot 版本下可能丢失时间模块或类型信息。
        ObjectMapper cacheObjectMapper = applicationObjectMapper.copy();
        cacheObjectMapper.registerModule(new JavaTimeModule());
        cacheObjectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        cacheObjectMapper.activateDefaultTyping(
                BasicPolymorphicTypeValidator.builder()
                        .allowIfSubType("com.lingque.geo.")
                        .allowIfSubType("java.util.")
                        .allowIfSubType("java.time.")
                        .build(),
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
        );
        GenericJackson2JsonRedisSerializer valueSerializer =
                new GenericJackson2JsonRedisSerializer(cacheObjectMapper);

        RedisCacheConfiguration defaultCfg = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(DEFAULT_TTL)
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(valueSerializer))
                .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> configs = new HashMap<>();
        configs.put(CACHE_PLATFORM_LIST, defaultCfg.entryTtl(Duration.ofMinutes(60)));
        configs.put(CACHE_TENANT_INFO,   defaultCfg.entryTtl(SHORT_TTL));

        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaultCfg)
                .withInitialCacheConfigurations(configs)
                .build();
    }

    /**
     * 发布升级后，旧缓存可能与新 DTO/序列化格式不兼容。读取失败时删除单个
     * 脏键并回源数据库，避免缓存迁移问题直接演变成业务接口 500。
     */
    @Bean
    public CacheErrorHandler cacheErrorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                logger.warn("缓存读取失败，已回源并清理脏键 cache={}, key={}: {}",
                        cache.getName(), key, exception.getMessage());
                try {
                    cache.evict(key);
                } catch (RuntimeException evictException) {
                    logger.warn("缓存脏键清理失败 cache={}, key={}: {}",
                            cache.getName(), key, evictException.getMessage());
                }
            }
        };
    }
}
