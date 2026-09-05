package com.lingque.geo.config;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.redis.spring.RedisLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * Enables ShedLock for all @Scheduled methods, using Redis as the lock store.
 *
 * <p>ShedLock guarantees that at most one JVM instance executes a given scheduled
 * task at any moment.  This prevents duplicate processing (e.g. duplicate AI crawling
 * jobs, duplicate notifications) in horizontally-scaled deployments.
 *
 * <p>Requires Redis to be configured via spring.data.redis.* in application.yml.
 * If Redis is unavailable the application starts normally but ShedLock will not
 * prevent concurrent task execution — monitor logs for "Could not find lock" warnings.
 */
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "${shedlock.defaults.lock-at-most-for:10m}",
                     defaultLockAtLeastFor = "${shedlock.defaults.lock-at-least-for:5s}")
public class ShedLockConfig {

  /**
   * Uses ShedLock's Redis provider backed by Spring Data Redis.
   * Keys are namespaced under "shedlock" and locks expire automatically.
   */
  @Bean
  public LockProvider lockProvider(RedisConnectionFactory connectionFactory) {
    return new RedisLockProvider(connectionFactory, "lingque-scheduler");
  }
}
