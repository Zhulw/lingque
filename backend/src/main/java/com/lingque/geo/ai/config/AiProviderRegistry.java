package com.lingque.geo.ai.config;

import com.lingque.geo.ai.provider.AiProvider;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * AI Provider 注册表。
 *
 * <p>收集 Spring 容器中所有 {@link AiProvider} 实现，按 {@code code()} 索引。
 */
@Component
public class AiProviderRegistry {

    private final Map<String, AiProvider> providers;

    public AiProviderRegistry(List<AiProvider> providers) {
        this.providers = providers.stream()
                .collect(Collectors.toMap(AiProvider::code, Function.identity()));
    }

    public AiProvider get(String code) {
        AiProvider provider = providers.get(code);
        if (provider == null) {
            throw new IllegalArgumentException("不支持的 AI Provider: " + code);
        }
        return provider;
    }

    public boolean contains(String code) {
        return providers.containsKey(code);
    }

    public Map<String, AiProvider> all() {
        return Map.copyOf(providers);
    }
}
