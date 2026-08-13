package com.lingque.geo.common.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.TimeUnit;

/**
 * Caffeine 本地缓存配置（一级缓存）。
 *
 * <p>用于热点只读数据，TTL 短（分钟级），防止缓存雪崩。
 * 所有 Bean 名称以 "l1Cache" 开头，供 RedisCacheConfig 的二级缓存引用。
 */
@Configuration
public class CaffeineCacheConfig {

    public static final String CACHE_BRAND_PROFILE  = "l1Cache:brand-profile";
    public static final String CACHE_TENANT_INFO    = "l1Cache:tenant-info";
    public static final String CACHE_MEDIA_LIST     = "l1Cache:media-list";
    public static final String CACHE_PLATFORM_LIST  = "l1Cache:platform-list";
    public static final String CACHE_AI_PROVIDER_STATUS = "l1Cache:ai-provider-status";

    @Bean
    @Primary
    public CacheManager caffeineCacheManager() {
        CaffeineCacheManager mgr = new CaffeineCacheManager(
                CACHE_BRAND_PROFILE, CACHE_TENANT_INFO,
                CACHE_MEDIA_LIST, CACHE_PLATFORM_LIST,
                CACHE_AI_PROVIDER_STATUS
        );
        mgr.setCaffeine(cacheBuilder(1000, 5));
        return mgr;
    }

    @Bean(CACHE_BRAND_PROFILE)
    public Cache<String, Object> brandProfileCache() {
        return cacheBuilder(1000, 5).build();
    }

    @Bean(CACHE_TENANT_INFO)
    public Cache<String, Object> tenantInfoCache() {
        return cacheBuilder(1000, 5).build();
    }

    @Bean(CACHE_MEDIA_LIST)
    public Cache<String, Object> mediaListCache() {
        return cacheBuilder(1000, 5).build();
    }

    @Bean(CACHE_PLATFORM_LIST)
    public Cache<String, Object> platformListCache() {
        return cacheBuilder(200, 30).build();
    }

    @Bean(CACHE_AI_PROVIDER_STATUS)
    public Cache<String, Object> aiProviderStatusCache() {
        return cacheBuilder(50, 5).build();
    }

    private Caffeine<Object, Object> cacheBuilder(long maximumSize, long ttlMinutes) {
        return Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .expireAfterWrite(ttlMinutes, TimeUnit.MINUTES)
                .recordStats();
    }
}
