package com.lingque.geo.visibility.provider;

import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;

public interface AiProvider {

    String providerCode();

    String modelName();

    AiChatResult chat(AiChatRequest request);
}
