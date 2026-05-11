package com.apitestforge.modules.importer;

import com.apitestforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/projects/{projectId}/imports")
public class OpenApiImportController {
    private final OpenApiImportService importService;

    public OpenApiImportController(OpenApiImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/file")
    public ApiResponse<ImportResultResponse> importFile(
            @PathVariable Long projectId,
            @RequestParam("file") MultipartFile file) throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        return ApiResponse.ok(importService.importContent(projectId, file.getOriginalFilename(), "FILE", null, content));
    }

    @PostMapping("/url")
    public ApiResponse<ImportResultResponse> importUrl(
            @PathVariable Long projectId,
            @Valid @RequestBody ImportUrlRequest request) {
        return ApiResponse.ok(importService.importUrl(projectId, request));
    }

    @GetMapping
    public ApiResponse<String> history() {
        return ApiResponse.ok("Import history will be added after MVP import flow is stable.");
    }
}
