package com.apitestforge.modules.performance;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("performance_test_error")
public class PerformanceTestError {
    private Long id;
    private Long performanceTestId;
    private String errorMessage;
    private Integer count;
}
