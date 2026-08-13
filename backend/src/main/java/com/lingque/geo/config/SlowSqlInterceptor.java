package com.lingque.geo.config;

import java.util.concurrent.TimeUnit;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Logs mapper identifiers exceeding the configured latency budget. */
@Component
@Intercepts({
    @Signature(type = Executor.class, method = "query",
        args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
    @Signature(type = Executor.class, method = "update",
        args = {MappedStatement.class, Object.class})
})
public class SlowSqlInterceptor implements Interceptor {
  private static final Logger log = LoggerFactory.getLogger(SlowSqlInterceptor.class);
  private final long thresholdMs;

  public SlowSqlInterceptor(@Value("${lingque.database.slow-query-threshold:100ms}") java.time.Duration threshold) {
    this.thresholdMs = Math.max(1, threshold.toMillis());
  }

  @Override
  public Object intercept(Invocation invocation) throws Throwable {
    long started = System.nanoTime();
    try {
      return invocation.proceed();
    } finally {
      long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
      if (elapsedMs >= thresholdMs) {
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        log.warn("Slow SQL mapper detected: mapperId={}, command={}, elapsedMs={}, thresholdMs={}",
            statement.getId(), statement.getSqlCommandType(), elapsedMs, thresholdMs);
      }
    }
  }
}
