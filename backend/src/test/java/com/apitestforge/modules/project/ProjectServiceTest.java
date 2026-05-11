package com.apitestforge.modules.project;

import com.apitestforge.modules.auth.UserPrincipal;
import com.apitestforge.modules.endpoint.ApiEndpoint;
import com.apitestforge.modules.endpoint.ApiEndpointMapper;
import com.apitestforge.modules.execution.TestRun;
import com.apitestforge.modules.execution.TestRunMapper;
import com.apitestforge.modules.testcase.TestCase;
import com.apitestforge.modules.testcase.TestCaseMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProjectServiceTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void overviewAggregatesOwnedProjectAssetsAndRecentPassRate() {
        ProjectMapper projectMapper = mock(ProjectMapper.class);
        ApiEndpointMapper endpointMapper = mock(ApiEndpointMapper.class);
        TestCaseMapper testCaseMapper = mock(TestCaseMapper.class);
        TestRunMapper testRunMapper = mock(TestRunMapper.class);
        Project project = new Project();
        project.setId(10L);
        project.setOwnerId(7L);
        when(projectMapper.selectById(10L)).thenReturn(project);
        when(endpointMapper.selectCount(ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.Wrapper<ApiEndpoint>>any())).thenReturn(3L);
        ApiEndpoint endpoint = new ApiEndpoint();
        endpoint.setId(100L);
        when(endpointMapper.selectList(ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.Wrapper<ApiEndpoint>>any())).thenReturn(List.of(endpoint));
        when(testCaseMapper.selectCount(ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.Wrapper<TestCase>>any())).thenReturn(8L);
        TestRun first = new TestRun();
        first.setTotal(3);
        first.setPassed(2);
        TestRun second = new TestRun();
        second.setTotal(1);
        second.setPassed(1);
        when(testRunMapper.selectList(any())).thenReturn(List.of(first, second));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new UserPrincipal(7L, "admin"), null, List.of()));

        ProjectOverviewResponse overview = new ProjectService(projectMapper, endpointMapper, testCaseMapper, testRunMapper).overview(10L);

        assertThat(overview.interfaceCount()).isEqualTo(3);
        assertThat(overview.caseCount()).isEqualTo(8);
        assertThat(overview.recentPassRate()).isEqualTo("75.00%");
    }
}
