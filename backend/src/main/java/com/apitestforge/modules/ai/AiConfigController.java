package com.apitestforge.modules.ai;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai-config")
public class AiConfigController {
    private final AiConfigService aiConfigService;

    public AiConfigController(AiConfigService aiConfigService) {
        this.aiConfigService = aiConfigService;
    }

    @GetMapping
    public ApiResponse<AiConfigResponse> get() {
        return ApiResponse.ok(aiConfigService.get());
    }

    @PutMapping
    public ApiResponse<AiConfigResponse> save(@Valid @RequestBody AiConfigRequest request) {
        return ApiResponse.ok(aiConfigService.save(request));
    }
}
