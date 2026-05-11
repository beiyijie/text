package com.apitestforge.modules.execution;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("test_run")
public class TestRun {
    private Long id;
    private Long projectId;
    private Long envId;
    private String runType;
    private Long targetId;
    private String status;
    private Integer total;
    private Integer passed;
    private Integer failed;
    private BigDecimal passRate;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private Long createdBy;
}
