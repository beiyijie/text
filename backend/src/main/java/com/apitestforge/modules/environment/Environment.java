package com.apitestforge.modules.environment;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("environment")
public class Environment {
    private Long id;
    private Long projectId;
    private String name;
    private String baseUrl;
    private String headersJson;
    private String variablesJson;
    private Integer timeoutMs;
    private String envType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
