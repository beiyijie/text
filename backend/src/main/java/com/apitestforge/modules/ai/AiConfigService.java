package com.apitestforge.modules.ai;

import com.apitestforge.common.BusinessException;
import org.springframework.stereotype.Service;

@Service
public class AiConfigService {
    private static final long CONFIG_ID = 1L;

    private final AiConfigMapper aiConfigMapper;

    public AiConfigService(AiConfigMapper aiConfigMapper) {
        this.aiConfigMapper = aiConfigMapper;
    }

    public AiConfig getConfig() {
        AiConfig config = aiConfigMapper.selectById(CONFIG_ID);
        if (config != null) {
            return config;
        }
        AiConfig defaults = new AiConfig();
        defaults.setId(CONFIG_ID);
        defaults.setEnabled(false);
        defaults.setProvider("OPENAI_COMPATIBLE");
        defaults.setBaseUrl("");
        defaults.setApiKey("");
        defaults.setModel("");
        return defaults;
    }

    public AiConfigResponse get() {
        return AiConfigResponse.from(getConfig());
    }

    public AiConfigResponse save(AiConfigRequest request) {
        AiConfig config = getConfig();
        config.setId(CONFIG_ID);
        config.setEnabled(Boolean.TRUE.equals(request.enabled()));
        config.setProvider(request.provider());
        config.setBaseUrl(valueOrEmpty(request.baseUrl()));
        if (request.apiKey() != null && !request.apiKey().isBlank()) {
            config.setApiKey(request.apiKey());
        }
        config.setModel(valueOrEmpty(request.model()));
        if (Boolean.TRUE.equals(config.getEnabled())) {
            validateEnabledConfig(config);
        }
        if (aiConfigMapper.selectById(CONFIG_ID) == null) {
            aiConfigMapper.insert(config);
        } else {
            aiConfigMapper.updateById(config);
        }
        return AiConfigResponse.from(config);
    }

    public void validateEnabledConfig(AiConfig config) {
        if (!"OPENAI_COMPATIBLE".equals(config.getProvider())) {
            throw new BusinessException(400, "Unsupported AI provider");
        }
        if (config.getBaseUrl() == null || config.getBaseUrl().isBlank()) {
            throw new BusinessException(400, "AI baseUrl is required");
        }
        if (config.getApiKey() == null || config.getApiKey().isBlank()) {
            throw new BusinessException(400, "AI apiKey is required");
        }
        if (config.getModel() == null || config.getModel().isBlank()) {
            throw new BusinessException(400, "AI model is required");
        }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
