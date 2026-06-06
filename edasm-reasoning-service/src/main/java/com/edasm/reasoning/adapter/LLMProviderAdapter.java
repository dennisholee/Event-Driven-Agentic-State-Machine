package com.edasm.reasoning.adapter;

import com.edasm.reasoning.model.LLMRequest;
import com.edasm.reasoning.model.LLMResponse;

public interface LLMProviderAdapter {

    LLMResponse invoke(LLMRequest request);

    LLMResponse invokeWithFallback(LLMRequest request);

    String getProviderName();

    boolean isAvailable();

    int getPriority();
}