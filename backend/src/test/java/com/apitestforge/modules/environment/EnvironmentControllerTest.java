package com.apitestforge.modules.environment;

import com.apitestforge.common.GlobalExceptionHandler;
import com.apitestforge.security.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EnvironmentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class EnvironmentControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EnvironmentService environmentService;

    @MockBean
    private JwtService jwtService;

    @Test
    void createEnvironmentUnderProject() throws Exception {
        EnvironmentRequest request = new EnvironmentRequest("测试环境", "https://api.example.com", "{}", "{}", 5000, "TEST");
        Mockito.when(environmentService.create(1L, request))
                .thenReturn(new EnvironmentResponse(2L, 1L, "测试环境", "https://api.example.com", "{}", "{}", 5000, "TEST"));

        mockMvc.perform(post("/api/projects/1/environments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"测试环境\",\"baseUrl\":\"https://api.example.com\",\"headersJson\":\"{}\",\"variablesJson\":\"{}\",\"timeoutMs\":5000,\"envType\":\"TEST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(2))
                .andExpect(jsonPath("$.data.baseUrl").value("https://api.example.com"));
    }

    @Test
    void listProjectEnvironments() throws Exception {
        Mockito.when(environmentService.listByProject(1L))
                .thenReturn(List.of(new EnvironmentResponse(2L, 1L, "测试环境", "https://api.example.com", "{}", "{}", 5000, "TEST")));

        mockMvc.perform(get("/api/projects/1/environments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("测试环境"));
    }
}
