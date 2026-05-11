package com.apitestforge.modules.endpoint;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("api_endpoint")
public class ApiEndpoint {
    private Long id;
    private Long projectId;
    private Long moduleId;
    private String name;
    private String method;
    private String path;
    private String description;
    private String requestSchemaJson;
    private String responseSchemaJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
