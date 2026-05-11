package com.apitestforge.modules.report;

import com.apitestforge.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/dashboard/stats")
    public ApiResponse<DashboardStatsResponse> dashboardStats() {
        return ApiResponse.ok(reportService.getDashboardStats());
    }

    @GetMapping("/projects/{projectId}/runs")
    public ApiResponse<List<RunSummaryResponse>> listRuns(@PathVariable Long projectId) {
        return ApiResponse.ok(reportService.listRuns(projectId));
    }

    @GetMapping("/endpoints/{apiId}/runs")
    public ApiResponse<List<RunSummaryResponse>> listEndpointRuns(@PathVariable Long apiId) {
        return ApiResponse.ok(reportService.listEndpointRuns(apiId));
    }

    @GetMapping("/runs/{runId}")
    public ApiResponse<RunReportResponse> runReport(@PathVariable Long runId) {
        return ApiResponse.ok(reportService.getRunReport(runId));
    }

    @GetMapping("/projects/{projectId}/reports/overview")
    public ApiResponse<ProjectReportResponse> projectReport(@PathVariable Long projectId) {
        return ApiResponse.ok(reportService.getProjectReport(projectId));
    }
}
