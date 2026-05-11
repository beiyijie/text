package com.apitestforge.modules.importer;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("api_doc")
public class ApiDoc {
    private Long id;
    private Long projectId;
    private String name;
    private String sourceType;
    private String sourceUrl;
    private String contentJson;
    private LocalDateTime createdAt;
}
