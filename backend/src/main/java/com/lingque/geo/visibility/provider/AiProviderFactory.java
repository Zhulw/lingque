package com.lingque.geo.visibility.provider;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Deprecated
@Component
public class AiProviderFactory {

    private final Map<String, AiProvider> providerMap;

    public AiProviderFactory(List<AiProvider> providers) {
        this.providerMap = providers.stream()
                .collect(Collectors.toMap(AiProvider::providerCode, Function.identity()));
    }

    public AiProvider getProvider(String providerCode) {
        AiProvider provider = providerMap.get(providerCode);
        if (provider == null) {
            throw new IllegalArgumentException("不支持的 AI Provider: " + providerCode);
        }
        return provider;
    }
}
